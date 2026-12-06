package io.github.rickygamer28.silentcrossroads.compat.metalworks;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Part of the Gear Forge wall. Must touch a Foundry drain so the forge can pull molten metal.
 */
public class GearForgeLinkBlock extends Block {
    public GearForgeLinkBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.silentcrossroads.gear_forge_link.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
