package io.github.rickygamer28.silentcrossroads.mixin;

import cy.jdkdigital.productivemetalworks.common.datamap.FuelMap;
import cy.jdkdigital.productivemetalworks.recipe.ItemMeltingRecipe;
import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import io.github.rickygamer28.silentcrossroads.compat.metalworks.AlloyMelting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Productive Metalworks' melting recipes turn an item into a fixed fluid, but an alloy ingot's mix lives
 * on the item. Answer the lookup for Silent Gear alloy ingots with molten alloy of their mix.
 */
@Mixin(targets = "cy.jdkdigital.productivemetalworks.util.RecipeHelper", remap = false)
public abstract class RecipeHelperMixin {
    @Inject(method = "getItemMeltingRecipe", at = @At("HEAD"), cancellable = true, remap = false)
    private static void silentcrossroads$meltAlloyIngots(Level level, ItemStack item, FuelMap fuelData,
                                                     CallbackInfoReturnable<RecipeHolder<ItemMeltingRecipe>> cir) {
        if (!SilentCrossroads.metalworksLoaded || fuelData == null || !AlloyMelting.isAlloyIngot(item)) return;
        try {
            cir.setReturnValue(AlloyMelting.recipeFor(level, item, fuelData));
        } catch (Exception e) {
            SilentCrossroads.LOGGER.warn("Could not work out how {} melts", item, e);
        }
    }
}
