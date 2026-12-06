package io.github.rickygamer28.silentcrossroads.compat.metalworks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;

/** The Gear Forge has no item slots: everything happens through the screen's buttons. */
public class GearForgeMenu extends AbstractContainerMenu {
    private final GearForgeBlockEntity forge;
    private final ContainerLevelAccess access;

    public GearForgeMenu(int containerId, Inventory inventory, GearForgeBlockEntity forge) {
        super(MetalworksCompat.GEAR_FORGE_MENU.get(), containerId);
        this.forge = forge;
        this.access = ContainerLevelAccess.create(forge.getLevel(), forge.getBlockPos());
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
        return ItemStack.EMPTY;
    }
}
