package io.github.rickygamer28.silentcrossroads.compat.metalworks;

import cy.jdkdigital.productivemetalworks.common.datamap.FuelMap;
import cy.jdkdigital.productivemetalworks.recipe.ItemMeltingRecipe;
import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.item.CompoundMaterialItem;
import net.silentchaos512.gear.setup.SgItems;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Silent Gear alloy ingots melt in the Foundry into molten alloy of the same mix (90 mB each), as long as
 * every metal in them melts on its own. Hooked into Productive Metalworks' melting lookup by a mixin.
 */
public final class AlloyMelting {
    private static final ResourceLocation RECIPE_ID = SilentCrossroads.id("alloy_melting");
    /**
     * Productive Metalworks asks "what does this item melt into?" with a fake 100000-degree fuel when it
     * maps items to fluids for casting. Answering that for alloy ingots would make Silent Gear Metalworks
     * treat molten alloy as a generic alloy, so only real Foundry fuel gets an answer.
     */
    private static final int PROBE_TEMPERATURE = 100000;

    private AlloyMelting() {}

    public static boolean isAlloyIngot(ItemStack stack) {
        return !stack.isEmpty() && stack.is(SgItems.ALLOY_INGOT.get());
    }

    /** The molten alloy this ingot melts into, or empty if one of its metals can't melt. */
    public static FluidStack moltenFor(Level level, ItemStack stack) {
        if (!isAlloyIngot(stack)) return FluidStack.EMPTY;
        List<MaterialInstance> subs = CompoundMaterialItem.getSubMaterials(stack);
        if (subs.size() < 2) return FluidStack.EMPTY;

        List<ResourceLocation> ids = new ArrayList<>();
        for (MaterialInstance sub : subs) {
            ResourceLocation id = sub.getId();
            if (id == null || !MetalMaterialMap.isMeltableMetal(level, id)) return FluidStack.EMPTY;
            ids.add(id);
        }
        return MoltenAlloy.createFromIds(ids, MoltenAlloy.INGOT);
    }

    private static int meltTemperature(Level level, List<ResourceLocation> ids) {
        int temp = 0;
        for (ResourceLocation id : ids) temp = Math.max(temp, MetalMaterialMap.meltTemperature(level, id));
        return temp;
    }

    /** Called from the mixin. Null means "no melting recipe". */
    @Nullable
    public static RecipeHolder<ItemMeltingRecipe> recipeFor(Level level, ItemStack stack, FuelMap fuel) {
        if (fuel.temperature() >= PROBE_TEMPERATURE) return null;
        FluidStack molten = moltenFor(level, stack);
        if (molten.isEmpty()) return null;

        int temp = meltTemperature(level, MoltenAlloy.materialIds(molten));
        if (fuel.temperature() < temp) return null;
        return new RecipeHolder<>(RECIPE_ID, new ItemMeltingRecipe(Ingredient.of(stack.getItem()), List.of(molten), temp, 0));
    }
}
