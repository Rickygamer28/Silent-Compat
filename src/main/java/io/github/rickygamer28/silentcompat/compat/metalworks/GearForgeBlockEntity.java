package io.github.rickygamer28.silentcompat.compat.metalworks;

import io.github.rickygamer28.silentcompat.SilentCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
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
 */
public class GearForgeBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_BLUEPRINT = 0;
    public static final int SLOT_OUTPUT = 1;
    /** Ready-made Silent Gear alloys (alloy ingot, crude/super alloy, hybrid gem) can be forged directly. */
    public static final int SLOT_ALLOY = 2;

    public static final int STATUS_NOT_FORMED = 0;
    public static final int STATUS_NO_FOUNDRY = 1;
    public static final int STATUS_READY = 2;

    public static final int BUTTON_FORGE = 0;
    public static final int BUTTON_DUMP = 1;
    public static final int BUTTON_PULL = 100;
    public static final int BUTTON_RETURN = 200;

    /** Most ingots' worth of metal the basin holds when no blueprint is inserted. */
    public static final int MAX_UNITS = 16;
    /** Same limit as Silent Gear's Metal Alloyer. */
    public static final int MAX_METALS = 6;
    public static final int MAX_VIEW = 7;

    private static final TagKey<Block> FOUNDRY_DRAINS = TagKey.create(Registries.BLOCK,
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
    private final List<FluidStack> basin = new ArrayList<>();
    /** Unit size (mB per ingot) of each basin fluid, kept in step with {@link #basin}. Server and client. */
    private final List<Integer> basinUnits = new ArrayList<>();
    /** Usable fluids currently in the connected Foundry, synced to the client for the screen. */
    private final List<FluidStack> foundryView = new ArrayList<>();
    private final List<Integer> foundryUnits = new ArrayList<>();

    private final List<BlockPos> links = new ArrayList<>();
    private int status = STATUS_NOT_FORMED;
    private int requiredUnits = 0;
    private int ticks = 0;

    public GearForgeBlockEntity(BlockPos pos, BlockState state) {
        super(MetalworksCompat.GEAR_FORGE_BLOCK_ENTITY.get(), pos, state);
    }

    // ------------------------------------------------------------------ accessors used by the menu/screen

    public ItemStackHandler getItems() {
        return items;
    }

    public List<FluidStack> getBasin() {
        return basin;
    }

    public List<Integer> getBasinUnits() {
        return basinUnits;
    }

    public List<FluidStack> getFoundryView() {
        return foundryView;
    }

    public List<Integer> getFoundryUnits() {
        return foundryUnits;
    }

    public int getStatus() {
        return status;
    }

    public int getRequiredUnits() {
        return requiredUnits;
    }

    public int getBasinUnitCount() {
        int total = 0;
        for (int i = 0; i < basin.size(); i++) {
            int unit = basinUnits.get(i);
            if (unit > 0) total += basin.get(i).getAmount() / unit;
        }
        return total;
    }

    // ------------------------------------------------------------------ ticking

    public void serverTick() {
        ticks++;
        if (ticks % 20 == 0) {
            checkStructureNow();
        } else if (ticks % 10 == 0) {
            refreshFoundryView();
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

        boolean viewChanged = refreshFoundryViewInternal();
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

    private void refreshFoundryView() {
        if (refreshFoundryViewInternal()) sync();
    }

    /** @return true if what the screen shows has changed */
    private boolean refreshFoundryViewInternal() {
        if (level == null) return false;

        List<FluidStack> newView = new ArrayList<>();
        List<Integer> newUnits = new ArrayList<>();
        IFluidHandler handler = status == STATUS_READY ? findFoundry() : null;
        if (handler == null && status == STATUS_READY) {
            status = STATUS_NO_FOUNDRY;
        }

        if (handler != null) {
            for (int tank = 0; tank < handler.getTanks() && newView.size() < MAX_VIEW; tank++) {
                FluidStack fluid = handler.getFluidInTank(tank);
                MetalMaterialMap.Entry entry = MetalMaterialMap.get(level, fluid);
                if (entry != null && fluid.getAmount() >= entry.unitAmount()) {
                    newView.add(fluid.copy());
                    newUnits.add(entry.unitAmount());
                }
            }
        }

        boolean changed = newView.size() != foundryView.size();
        for (int i = 0; !changed && i < newView.size(); i++) {
            FluidStack a = newView.get(i);
            FluidStack b = foundryView.get(i);
            changed = !FluidStack.isSameFluidSameComponents(a, b) || a.getAmount() != b.getAmount();
        }
        if (changed) {
            foundryView.clear();
            foundryView.addAll(newView);
            foundryUnits.clear();
            foundryUnits.addAll(newUnits);
        }
        return changed;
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
            forge(player);
        } else if (id == BUTTON_DUMP) {
            returnAll(player);
        } else if (id >= BUTTON_RETURN) {
            returnUnit(id - BUTTON_RETURN, player);
        } else if (id >= BUTTON_PULL) {
            pullUnit(id - BUTTON_PULL, player);
        }
        sync();
    }

    private void pullUnit(int index, Player player) {
        if (index < 0 || index >= foundryView.size()) return;
        IFluidHandler foundry = findFoundry();
        if (foundry == null) {
            tell(player, "no_foundry");
            return;
        }

        FluidStack wanted = foundryView.get(index);
        MetalMaterialMap.Entry entry = MetalMaterialMap.get(level, wanted);
        if (entry == null) return;
        int unit = entry.unitAmount();

        int limit = requiredUnits > 0 ? requiredUnits : MAX_UNITS;
        if (getBasinUnitCount() + 1 > limit) {
            tell(player, "basin_full", limit);
            return;
        }
        int basinIndex = indexInBasin(wanted);
        if (basinIndex < 0 && basin.size() >= MAX_METALS) {
            tell(player, "too_many_metals", MAX_METALS);
            return;
        }

        FluidStack request = wanted.copyWithAmount(unit);
        FluidStack simulated = foundry.drain(request, IFluidHandler.FluidAction.SIMULATE);
        if (simulated.getAmount() < unit) {
            tell(player, "not_enough_metal");
            return;
        }
        FluidStack drained = foundry.drain(request, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) return;

        if (basinIndex >= 0) {
            basin.get(basinIndex).grow(drained.getAmount());
        } else {
            basin.add(drained.copy());
            basinUnits.add(unit);
        }
        setChanged();
        refreshFoundryViewInternal();
    }

    private void returnUnit(int index, Player player) {
        if (index < 0 || index >= basin.size()) return;
        IFluidHandler foundry = findFoundry();
        if (foundry == null) {
            tell(player, "no_foundry");
            return;
        }
        FluidStack fluid = basin.get(index);
        int unit = Math.min(basinUnits.get(index), fluid.getAmount());
        int filled = foundry.fill(fluid.copyWithAmount(unit), IFluidHandler.FluidAction.EXECUTE);
        if (filled <= 0) {
            tell(player, "foundry_full");
            return;
        }
        fluid.shrink(filled);
        if (fluid.isEmpty()) {
            basin.remove(index);
            basinUnits.remove(index);
        }
        setChanged();
        refreshFoundryViewInternal();
    }

    private void returnAll(@Nullable Player player) {
        IFluidHandler foundry = findFoundry();
        if (foundry == null) {
            if (player != null) tell(player, "no_foundry");
            return;
        }
        for (int i = basin.size() - 1; i >= 0; i--) {
            FluidStack fluid = basin.get(i);
            int filled = foundry.fill(fluid.copy(), IFluidHandler.FluidAction.EXECUTE);
            fluid.shrink(filled);
            if (fluid.isEmpty()) {
                basin.remove(i);
                basinUnits.remove(i);
            }
        }
        setChanged();
        refreshFoundryViewInternal();
    }

    private void forge(Player player) {
        assert level != null;
        if (status == STATUS_NOT_FORMED) {
            tell(player, "not_formed");
            return;
        }

        ItemStack blueprint = items.getStackInSlot(SLOT_BLUEPRINT);
        BlueprintParts.PartInfo info = BlueprintParts.find(level, blueprint);
        if (info == null) {
            tell(player, "no_blueprint");
            return;
        }
        if (!items.getStackInSlot(SLOT_OUTPUT).isEmpty()) {
            tell(player, "output_full");
            return;
        }

        MaterialInstance material;
        ItemStack alloyInput = items.getStackInSlot(SLOT_ALLOY);
        boolean useAlloyItems = basin.isEmpty() && !alloyInput.isEmpty();

        if (useAlloyItems) {
            // Item mode: forge the part from ready-made alloy items
            if (alloyInput.getCount() < info.materialCount()) {
                tell(player, "wrong_amount", info.materialCount(), alloyInput.getCount());
                return;
            }
            material = MaterialInstance.from(alloyInput.copyWithCount(1));
            if (material == null) {
                tell(player, "bad_alloy");
                return;
            }
        } else {
            // Molten mode: forge the part from the metals in the basin
            int have = getBasinUnitCount();
            if (have != info.materialCount()) {
                tell(player, "wrong_amount", info.materialCount(), have);
                return;
            }

            // How many ingots of each metal are in the basin
            Map<MetalMaterialMap.Entry, Integer> counts = new LinkedHashMap<>();
            for (FluidStack fluid : basin) {
                MetalMaterialMap.Entry entry = MetalMaterialMap.get(level, fluid);
                if (entry == null) {
                    tell(player, "unknown_metal", fluid.getHoverName());
                    return;
                }
                counts.merge(entry, fluid.getAmount() / entry.unitAmount(), Integer::sum);
            }

            if (counts.size() == 1) {
                material = counts.keySet().iterator().next().instance();
            } else {
                material = makeAlloy(counts);
                if (material == null) {
                    tell(player, "bad_alloy");
                    return;
                }
            }
        }

        var partType = info.partItem().getPartType();
        if (!material.allowedInPart(partType) || !material.isCraftingAllowed(partType, info.partItem().getGearType())) {
            tell(player, "not_allowed", material.getDisplayName(partType, ItemStack.EMPTY));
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
            basinUnits.clear();
        }

        // Blueprints are kept, single-use templates are used up (same as the crafting table)
        if (!blueprint.hasCraftingRemainingItem()) {
            ItemStack copy = blueprint.copy();
            copy.shrink(1);
            items.setStackInSlot(SLOT_BLUEPRINT, copy);
        }
        setChanged();
    }

    /**
     * Mixes the metals into a Silent Gear alloy, exactly like the Metal Alloyer would, keeping the
     * ratio but reducing it (6 iron + 2 copper becomes 3 iron : 1 copper).
     */
    @Nullable
    private static MaterialInstance makeAlloy(Map<MetalMaterialMap.Entry, Integer> counts) {
        int gcd = 0;
        for (int c : counts.values()) gcd = gcd(gcd, c);
        if (gcd <= 0) return null;

        List<MaterialInstance> list = new ArrayList<>();
        for (Map.Entry<MetalMaterialMap.Entry, Integer> e : counts.entrySet()) {
            for (int i = 0; i < e.getValue() / gcd; i++) {
                list.add(e.getKey().instance());
            }
        }

        try {
            ItemStack alloy = SgItems.ALLOY_INGOT.get().create(list, 1);
            return MaterialInstance.from(alloy);
        } catch (Exception e) {
            SilentCompat.LOGGER.warn("Gear Forge could not make an alloy from {}", list, e);
            return null;
        }
    }

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    private int indexInBasin(FluidStack fluid) {
        for (int i = 0; i < basin.size(); i++) {
            if (FluidStack.isSameFluidSameComponents(basin.get(i), fluid)) return i;
        }
        return -1;
    }

    private static void tell(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("message.silentcompat.gear_forge." + key, args), true);
    }

    /** Block broken: drop items, pour the basin back into the Foundry if it is still there. */
    public void onBroken() {
        if (level == null || level.isClientSide) return;
        if (!basin.isEmpty()) {
            returnAll(null);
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
        readFluids(tag.getList("Basin", Tag.TAG_COMPOUND), basin, basinUnits, registries);
        readFluids(tag.getList("Foundry", Tag.TAG_COMPOUND), foundryView, foundryUnits, registries);
        status = tag.getInt("Status");
        requiredUnits = tag.getInt("Required");
    }

    private void writeSynced(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("Basin", writeFluids(basin, basinUnits, registries));
        tag.put("Foundry", writeFluids(foundryView, foundryUnits, registries));
        tag.putInt("Status", status);
        tag.putInt("Required", requiredUnits);
    }

    private static ListTag writeFluids(List<FluidStack> fluids, List<Integer> units, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (int i = 0; i < fluids.size(); i++) {
            CompoundTag entry = new CompoundTag();
            entry.put("Fluid", fluids.get(i).saveOptional(registries));
            entry.putInt("Unit", units.get(i));
            list.add(entry);
        }
        return list;
    }

    private static void readFluids(ListTag list, List<FluidStack> fluids, List<Integer> units, HolderLookup.Provider registries) {
        fluids.clear();
        units.clear();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            FluidStack fluid = FluidStack.parseOptional(registries, entry.getCompound("Fluid"));
            if (!fluid.isEmpty()) {
                fluids.add(fluid);
                units.add(Math.max(1, entry.getInt("Unit")));
            }
        }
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
