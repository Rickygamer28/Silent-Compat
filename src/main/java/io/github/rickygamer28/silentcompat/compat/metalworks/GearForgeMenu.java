package io.github.rickygamer28.silentcompat.compat.metalworks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.silentchaos512.gear.item.CompoundMaterialItem;
import net.silentchaos512.gear.item.blueprint.IBlueprint;

public class GearForgeMenu extends AbstractContainerMenu {
    public static final int ALLOY_X = 8;
    public static final int BLUEPRINT_X = 30;
    public static final int OUTPUT_X = 80;
    public static final int SLOTS_Y = 106;
    public static final int INVENTORY_Y = 140;

    private final GearForgeBlockEntity forge;
    private final ContainerLevelAccess access;

    public GearForgeMenu(int containerId, Inventory inventory, GearForgeBlockEntity forge) {
        super(MetalworksCompat.GEAR_FORGE_MENU.get(), containerId);
        this.forge = forge;
        this.access = ContainerLevelAccess.create(forge.getLevel(), forge.getBlockPos());

        addSlot(new SlotItemHandler(forge.getItems(), GearForgeBlockEntity.SLOT_BLUEPRINT, BLUEPRINT_X, SLOTS_Y));
        addSlot(new SlotItemHandler(forge.getItems(), GearForgeBlockEntity.SLOT_OUTPUT, OUTPUT_X, SLOTS_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        addSlot(new SlotItemHandler(forge.getItems(), GearForgeBlockEntity.SLOT_ALLOY, ALLOY_X, SLOTS_Y));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
    }

    public static GearForgeMenu fromNetwork(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        var pos = buf.readBlockPos();
        if (inventory.player.level().getBlockEntity(pos) instanceof GearForgeBlockEntity forge) {
            return new GearForgeMenu(containerId, inventory, forge);
        }
        throw new IllegalStateException("No Gear Forge at " + pos);
    }

    public GearForgeBlockEntity getForge() {
        return forge;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        forge.handleButton(id, player);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, MetalworksCompat.GEAR_FORGE_CONTROLLER.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int playerStart = 3;
        int playerEnd = slots.size();

        if (index < playerStart) {
            // Forge -> player
            if (!moveItemStackTo(stack, playerStart, playerEnd, true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof IBlueprint) {
            // Player -> blueprint slot
            if (!moveItemStackTo(stack, GearForgeBlockEntity.SLOT_BLUEPRINT, GearForgeBlockEntity.SLOT_BLUEPRINT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof CompoundMaterialItem) {
            // Player -> alloy input slot
            if (!moveItemStackTo(stack, GearForgeBlockEntity.SLOT_ALLOY, GearForgeBlockEntity.SLOT_ALLOY + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }
}
