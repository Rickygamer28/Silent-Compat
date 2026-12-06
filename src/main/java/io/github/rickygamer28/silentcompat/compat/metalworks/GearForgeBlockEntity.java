package io.github.rickygamer28.silentcompat.compat.metalworks;

import io.github.rickygamer28.silentcompat.SilentCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.item.CompoundMaterialItem;
import net.silentchaos512.gear.item.blueprint.IBlueprint;
import net.silentchaos512.gear.setup.SgItems;
import net.silentchaos512.gear.setup.gear.PartTypes;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Gear Forge controller.
 *
 * <p>Structure (3x3, two layers high), seen from above, with the controller (C) facing outward:
 * <pre>
 *  bottom layer      top layer
 *    B B B            B B B
 *    B B B            B . B     . = open basin (air)
 *    B B B            B C B     C = controller, any B on the top ring may be a Link
 * </pre>
 * At least one top-ring brick must be a Gear Forge Link touching a Productive Metalworks Foundry drain.
 *
 * <p>What the Forge button makes:
 * <ul>
 *     <li>blueprint + metal in the basin: a part (one metal = plain part, several = alloy part)</li>
 *     <li>blueprint + empty basin + alloy items in the alloy slot: a part from those items</li>
 *     <li>no blueprint + two or more metals in the basin: molten alloy, poured back into the Foundry</li>
 * </ul>
 */
public class GearForgeBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_BLUEPRINT = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int SLOT_ALLOY = 2;

    public static final int STATUS_NOT_FORMED = 0;
    public static final int STATUS_NO_FOUNDRY = 1;
    public static final int STATUS_READY = 2;

    // Button ids stay small: vanilla sends them in a tiny packet field
    public static final int BUTTON_FORGE = 0;
    public static final int BUTTON_DUMP = 1;
    public static final int BUTTON_PULL = 10;
    public static final int BUTTON_PULL_ALL = 20;
    public static final int BUTTON_RETURN = 30;
    public static final int BUTTON_RETURN_ALL = 40;

    /** Most ingots' worth of metal the basin holds when no blueprint is inserted. */
    public static final int MAX_UNITS = 16;
    /** Same limit as Silent Gear's Metal Alloyer. */
    public static final int MAX_METALS = 6;
    public static final int MAX_VIEW = 7;

    private static final TagKey<net.minecraft.world.level.block.Block> FOUNDRY_DRAINS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(MetalworksCompat.METALWORKS_ID, "foundry_drains"));

    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case SLOT_BLUEPRINT -> stack.getItem() instanceof IBlueprint;
                case SLOT_ALLOY -> stack.getItem() instanceof CompoundMaterialItem;
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (slot == SLOT_BLUEPRINT && level != null && !level.isClientSide) {
                updateRequiredUnits();
            }
        }
    };

    /** Molten metal waiting in the basin, in the order it was added. */
    private final List<MetalStack> basin = new ArrayList<>();
    /** Usable metals currently in the connected Foundry, synced to the client for the screen. */
    private final List<MetalStack> foundryView = new ArrayList<>();

    private final List<BlockPos> links = new ArrayList<>();
    private int status = STATUS_NOT_FORMED;
    private int requiredUnits = 0;
    private Component message = Component.empty();
    private boolean messageIsError = false;
    private long messageTime = -1000;
    private int ticks = 0;

    public GearForgeBlockEntity(BlockPos pos, BlockState state) {
        super(MetalworksCompat.GEAR_FORGE_BLOCK_ENTITY.get(), pos, state);
    }

    // ------------------------------------------------------------------ accessors used by the menu/screen

    public ItemStackHandler getItems() {
        return items;
    }

    public List<MetalStack> getBasin() {
        return basin;
    }

    public List<MetalStack> getFoundryView() {
        return foundryView;
    }

    public int getStatus() {
        return status;
    }

    public int getRequiredUnits() {
        return requiredUnits;
    }

    public Component getMessage() {
        return message;
    }

    public boolean isMessageError() {
        return messageIsError;
    }

    public long getMessageTime() {
        return messageTime;
    }

    public int getBasinUnitCount() {
        int total = 0;
        for (MetalStack stack : basin) total += stack.ingots();
        return total;
    }

    /** How many different Silent Gear metals are in the basin. */
    public int getBasinMetalCount() {
        return basin.size();
    }

    // ------------------------------------------------------------------ ticking

    public void serverTick() {
        ticks++;
        if (ticks % 20 == 0) {
            checkStructureNow();
        } else if (ticks % 10 == 0) {
            if (refreshFoundryView()) sync();
        }
    }

    public void checkStructureNow() {
        if (level == null || level.isClientSide) return;

        int oldStatus = status;
        links.clear();
        boolean formed = checkStructure();
        if (!formed) {
            status = STATUS_NOT_FORMED;
        } else {
            status = findFoundry() != null ? STATUS_READY : STATUS_NO_FOUNDRY;
        }

        BlockState state = getBlockState();
        if (state.hasProperty(GearForgeControllerBlock.FORMED) && state.getValue(GearForgeControllerBlock.FORMED) != formed) {
            level.setBlock(worldPosition, state.setValue(GearForgeControllerBlock.FORMED, formed), Block.UPDATE_ALL);
        }

        boolean viewChanged = refreshFoundryView();
        if (oldStatus != status || viewChanged) {
            sync();
        }
    }

    private boolean checkStructure() {
        assert level != null;
        BlockState state = getBlockState();
        if (!state.hasProperty(HorizontalDirectionalBlock.FACING)) return false;

        Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
        BlockPos center = worldPosition.relative(facing.getOpposite());

        // The basin opening must be empty
        if (!level.isEmptyBlock(center)) return false;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                // Bottom layer: all bricks
                BlockPos below = center.offset(dx, -1, dz);
                if (!level.getBlockState(below).is(MetalworksCompat.GEAR_FORGE_BRICKS.get())) return false;

                if (dx == 0 && dz == 0) continue;

                // Top ring: bricks, links, and this controller
                BlockPos ring = center.offset(dx, 0, dz);
                if (ring.equals(worldPosition)) continue;
                BlockState ringState = level.getBlockState(ring);
                if (ringState.is(MetalworksCompat.GEAR_FORGE_LINK.get())) {
                    links.add(ring.immutable());
                } else if (!ringState.is(MetalworksCompat.GEAR_FORGE_BRICKS.get())) {
                    return false;
                }
            }
        }
        return !links.isEmpty();
    }

    /** The Foundry's fluid handler, reached through a drain touching one of the links. */
    @Nullable
    private IFluidHandler findFoundry() {
        if (level == null) return null;
        for (BlockPos link : links) {
            for (Direction dir : Direction.values()) {
                BlockPos neighbor = link.relative(dir);
                if (!level.getBlockState(neighbor).is(FOUNDRY_DRAINS)) continue;
                IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, neighbor, dir.getOpposite());
                if (handler != null) return handler;
            }
        }
        return null;
    }

    /** @return true if what the screen shows has changed */
    private boolean refreshFoundryView() {
        if (level == null) return false;

        List<MetalStack> newView = new ArrayList<>();
        IFluidHandler handler = status == STATUS_READY ? findFoundry() : null;
        if (handler == null && status == STATUS_READY) {
            status = STATUS_NO_FOUNDRY;
        }

        if (handler != null) {
            for (int tank = 0; tank < handler.getTanks() && newView.size() < MAX_VIEW; tank++) {
                FluidStack fluid = handler.getFluidInTank(tank);
                MetalStack metal = toMetal(fluid);
                if (metal != null && metal.ingots() >= 1) {
                    newView.add(metal);
                }
            }
        }

        boolean changed = newView.size() != foundryView.size();
        for (int i = 0; !changed && i < newView.size(); i++) {
            changed = !newView.get(i).sameAs(foundryView.get(i));
        }
        if (changed) {
            foundryView.clear();
            foundryView.addAll(newView);
        }
        return changed;
    }

    /** Wraps a fluid with its Silent Gear metal, or null if it isn't one. */
    @Nullable
    private MetalStack toMetal(FluidStack fluid) {
        if (level == null || fluid.isEmpty()) return null;
        if (MoltenAlloy.is(fluid)) {
            if (MoltenAlloy.materialIds(fluid).isEmpty()) return null;
            return new MetalStack(fluid.copy(), MoltenAlloy.INGOT, fluid.getHoverName());
        }
        MetalMaterialMap.Entry entry = MetalMaterialMap.get(level, fluid);
        if (entry == null) return null;
        return new MetalStack(fluid.copy(), entry.unitAmount(), materialName(entry, fluid));
    }

    private static Component materialName(MetalMaterialMap.Entry entry, FluidStack fluid) {
        try {
            Component name = entry.instance().getDisplayName(PartTypes.MAIN.get(), ItemStack.EMPTY);
            if (!name.getString().isBlank()) return name;
        } catch (Exception ignored) {
            // fall through to the fluid's own name
        }
        return fluid.getHoverName();
    }

    private void updateRequiredUnits() {
        if (level == null) return;
        BlueprintParts.PartInfo info = BlueprintParts.find(level, items.getStackInSlot(SLOT_BLUEPRINT));
        int newRequired = info != null ? info.materialCount() : 0;
        if (newRequired != requiredUnits) {
            requiredUnits = newRequired;
            sync();
        }
    }

    // ------------------------------------------------------------------ button actions (server side)

    public void handleButton(int id, Player player) {
        if (level == null || level.isClientSide) return;

        if (id == BUTTON_FORGE) {
            forge();
        } else if (id == BUTTON_DUMP) {
            returnAll();
        } else if (id >= BUTTON_RETURN_ALL) {
            returnUnits(id - BUTTON_RETURN_ALL, Integer.MAX_VALUE);
        } else if (id >= BUTTON_RETURN) {
            returnUnits(id - BUTTON_RETURN, 1);
        } else if (id >= BUTTON_PULL_ALL) {
            pullUnits(id - BUTTON_PULL_ALL, Integer.MAX_VALUE);
        } else if (id >= BUTTON_PULL) {
            pullUnits(id - BUTTON_PULL, 1);
        }
        sync();
    }

    private void pullUnits(int index, int wantedIngots) {
        if (index < 0 || index >= foundryView.size()) return;
        IFluidHandler foundry = findFoundry();
        if (foundry == null) {
            error("no_foundry");
            return;
        }

        MetalStack wanted = foundryView.get(index);
        int limit = requiredUnits > 0 ? requiredUnits : MAX_UNITS;
        int space = limit - getBasinUnitCount();
        if (space <= 0) {
            error("basin_full", limit);
            return;
        }
        int basinIndex = indexInBasin(wanted.fluid);
        if (basinIndex < 0 && basin.size() >= MAX_METALS) {
            error("too_many_metals", MAX_METALS);
            return;
        }

        // An alloy can't be mixed again: it goes in the basin alone, to be forged into a part
        if (basinIndex < 0 && !basin.isEmpty() && (MoltenAlloy.is(wanted.fluid) || basinHasAlloy())) {
            error("alloy_alone");
            return;
        }

        int ingots = Math.min(wantedIngots, space);
        FluidStack request = wanted.fluid.copyWithAmount(wanted.unit * ingots);
        FluidStack simulated = foundry.drain(request, IFluidHandler.FluidAction.SIMULATE);
        int canTake = simulated.getAmount() / wanted.unit;
        if (canTake <= 0) {
            error("not_enough_metal");
            return;
        }
        FluidStack drained = foundry.drain(wanted.fluid.copyWithAmount(wanted.unit * canTake), IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) return;

        if (basinIndex >= 0) {
            basin.get(basinIndex).fluid.grow(drained.getAmount());
        } else {
            basin.add(new MetalStack(drained.copy(), wanted.unit, wanted.name));
        }
        clearMessage();
        setChanged();
        refreshFoundryView();
    }

    private void returnUnits(int index, int ingots) {
        if (index < 0 || index >= basin.size()) return;
        IFluidHandler foundry = findFoundry();
        if (foundry == null) {
            error("no_foundry");
            return;
        }
        MetalStack metal = basin.get(index);
        long amountLong = Math.min((long) metal.unit * ingots, metal.fluid.getAmount());
        int filled = foundry.fill(metal.fluid.copyWithAmount((int) amountLong), IFluidHandler.FluidAction.EXECUTE);
        if (filled <= 0) {
            error("foundry_full");
            return;
        }
        metal.fluid.shrink(filled);
        if (metal.fluid.isEmpty()) {
            basin.remove(index);
        }
        clearMessage();
        setChanged();
        refreshFoundryView();
    }

    private void returnAll() {
        IFluidHandler foundry = findFoundry();
        if (foundry == null) {
            error("no_foundry");
            return;
        }
        for (int i = basin.size() - 1; i >= 0; i--) {
            MetalStack metal = basin.get(i);
            int filled = foundry.fill(metal.fluid.copy(), IFluidHandler.FluidAction.EXECUTE);
            metal.fluid.shrink(filled);
            if (metal.fluid.isEmpty()) {
                basin.remove(i);
            }
        }
        if (!basin.isEmpty()) error("foundry_full");
        else clearMessage();
        setChanged();
        refreshFoundryView();
    }

    private void forge() {
        assert level != null;
        if (status == STATUS_NOT_FORMED) {
            error("not_formed");
            return;
        }

        ItemStack blueprint = items.getStackInSlot(SLOT_BLUEPRINT);
        if (blueprint.isEmpty()) {
            mixAlloy();
            return;
        }

        BlueprintParts.PartInfo info = BlueprintParts.find(level, blueprint);
        if (info == null) {
            error("bad_blueprint");
            return;
        }
        if (!items.getStackInSlot(SLOT_OUTPUT).isEmpty()) {
            error("output_full");
            return;
        }

        MaterialInstance material;
        ItemStack alloyInput = items.getStackInSlot(SLOT_ALLOY);
        boolean useAlloyItems = basin.isEmpty() && !alloyInput.isEmpty();

        if (useAlloyItems) {
            // Item mode: forge the part from ready-made alloy items
            if (alloyInput.getCount() < info.materialCount()) {
                error("wrong_amount_items", info.materialCount(), alloyInput.getCount());
                return;
            }
            material = MaterialInstance.from(alloyInput.copyWithCount(1));
            if (material == null) {
                error("bad_alloy");
                return;
            }
        } else {
            // Molten mode: forge the part from the metals in the basin
            if (basin.isEmpty()) {
                error("empty_basin");
                return;
            }
            int have = getBasinUnitCount();
            if (have != info.materialCount()) {
                error("wrong_amount", info.materialCount(), have);
                return;
            }
            material = basinMaterial();
            if (material == null) {
                error("bad_alloy");
                return;
            }
        }

        var partType = info.partItem().getPartType();
        if (!material.allowedInPart(partType) || !material.isCraftingAllowed(partType, info.partItem().getGearType())) {
            error("not_allowed", material.getDisplayName(partType, ItemStack.EMPTY));
            return;
        }

        ItemStack result = info.partItem().create(material, info.materialCount());
        result.setCount(info.resultCount());

        items.setStackInSlot(SLOT_OUTPUT, result);
        if (useAlloyItems) {
            ItemStack remaining = alloyInput.copy();
            remaining.shrink(info.materialCount());
            items.setStackInSlot(SLOT_ALLOY, remaining);
        } else {
            basin.clear();
        }

        // Blueprints are kept, single-use templates are used up (same as the crafting table)
        if (!blueprint.hasCraftingRemainingItem()) {
            ItemStack copy = blueprint.copy();
            copy.shrink(1);
            items.setStackInSlot(SLOT_BLUEPRINT, copy);
        }
        success("forged", result.getHoverName());
        setChanged();
    }

    /** No blueprint: mix two or more basin metals into molten alloy and pour it back into the Foundry. */
    private void mixAlloy() {
        if (basin.isEmpty()) {
            error("nothing_to_forge");
            return;
        }
        if (basinHasAlloy()) {
            error("already_alloy");
            return;
        }
        if (basin.size() < 2) {
            error("need_two_metals");
            return;
        }
        List<MaterialInstance> list = alloyMaterialList();
        if (list == null || MoltenAlloy.material(MoltenAlloy.create(list, MoltenAlloy.INGOT)) == null) {
            error("bad_alloy");
            return;
        }
        IFluidHandler foundry = findFoundry();
        if (foundry == null) {
            error("no_foundry");
            return;
        }

        int ingots = getBasinUnitCount();
        FluidStack alloy = MoltenAlloy.create(list, ingots * MoltenAlloy.INGOT);
        if (foundry.fill(alloy.copy(), IFluidHandler.FluidAction.SIMULATE) < alloy.getAmount()) {
            error("foundry_full");
            return;
        }
        foundry.fill(alloy.copy(), IFluidHandler.FluidAction.EXECUTE);

        basin.clear();
        success("mixed", ingots, alloy.getHoverName());
        setChanged();
        refreshFoundryView();
    }

    private boolean basinHasAlloy() {
        for (MetalStack metal : basin) {
            if (MoltenAlloy.is(metal.fluid)) return true;
        }
        return false;
    }

    /** The material the basin's metals make: the metal itself, or an alloy of all of them. */
    @Nullable
    private MaterialInstance basinMaterial() {
        if (basin.size() == 1 && MoltenAlloy.is(basin.getFirst().fluid)) {
            return MoltenAlloy.material(basin.getFirst().fluid);
        }
        if (basinHasAlloy()) return null;
        if (basin.size() == 1) {
            MetalMaterialMap.Entry entry = MetalMaterialMap.get(level, basin.getFirst().fluid);
            return entry != null ? entry.instance() : null;
        }
        List<MaterialInstance> list = alloyMaterialList();
        if (list == null) return null;
        try {
            return MaterialInstance.from(SgItems.ALLOY_INGOT.get().create(list, 1));
        } catch (Exception e) {
            SilentCompat.LOGGER.warn("Gear Forge could not make an alloy from {}", list, e);
            return null;
        }
    }

    /**
     * The basin's metals as an alloy recipe, keeping the ratio but reducing it
     * (6 iron + 2 copper becomes 3 iron : 1 copper).
     */
    @Nullable
    private List<MaterialInstance> alloyMaterialList() {
        Map<MetalMaterialMap.Entry, Integer> counts = new LinkedHashMap<>();
        for (MetalStack metal : basin) {
            if (MoltenAlloy.is(metal.fluid)) return null;
            MetalMaterialMap.Entry entry = MetalMaterialMap.get(level, metal.fluid);
            if (entry == null) return null;
            counts.merge(entry, metal.ingots(), Integer::sum);
        }
        int gcd = 0;
        for (int c : counts.values()) gcd = gcd(gcd, c);
        if (gcd <= 0) return null;

        List<MaterialInstance> list = new ArrayList<>();
        for (Map.Entry<MetalMaterialMap.Entry, Integer> e : counts.entrySet()) {
            for (int i = 0; i < e.getValue() / gcd; i++) {
                list.add(e.getKey().instance());
            }
        }
        return list;
    }

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    private int indexInBasin(FluidStack fluid) {
        for (int i = 0; i < basin.size(); i++) {
            if (FluidStack.isSameFluidSameComponents(basin.get(i).fluid, fluid)) return i;
        }
        return -1;
    }

    private void error(String key, Object... args) {
        setMessage(key, true, args);
    }

    private void success(String key, Object... args) {
        setMessage(key, false, args);
    }

    private void setMessage(String key, boolean isError, Object... args) {
        message = Component.translatable("message.silentcompat.gear_forge." + key, args);
        messageIsError = isError;
        messageTime = level != null ? level.getGameTime() : 0;
    }

    private void clearMessage() {
        message = Component.empty();
        messageTime = -1000;
    }

    /** Block broken: drop items, pour the basin back into the Foundry if it is still there. */
    public void onBroken() {
        if (level == null || level.isClientSide) return;
        if (!basin.isEmpty()) {
            returnAll();
        }
        for (int i = 0; i < items.getSlots(); i++) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, items.getStackInSlot(i));
        }
    }

    // ------------------------------------------------------------------ menu

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.silentcompat.gear_forge");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new GearForgeMenu(containerId, inventory, this);
    }

    // ------------------------------------------------------------------ saving and syncing

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        writeSynced(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) {
            items.deserializeNBT(registries, tag.getCompound("Items"));
        }
        MetalStack.loadList(tag.getList("Basin", Tag.TAG_COMPOUND), basin, registries);
        MetalStack.loadList(tag.getList("Foundry", Tag.TAG_COMPOUND), foundryView, registries);
        status = tag.getInt("Status");
        requiredUnits = tag.getInt("Required");
        Component msg = MetalStack.readComponent(tag, "Message", registries);
        message = msg != null ? msg : Component.empty();
        messageIsError = tag.getBoolean("MessageError");
        messageTime = tag.contains("MessageTime") ? tag.getLong("MessageTime") : -1000;
    }

    private void writeSynced(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("Basin", MetalStack.saveList(basin, registries));
        tag.put("Foundry", MetalStack.saveList(foundryView, registries));
        tag.putInt("Status", status);
        tag.putInt("Required", requiredUnits);
        MetalStack.writeComponent(tag, "Message", message, registries);
        tag.putBoolean("MessageError", messageIsError);
        tag.putLong("MessageTime", messageTime);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeSynced(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
