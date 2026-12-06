package io.github.rickygamer28.silentcrossroads.compat.metalworks;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.silentchaos512.gear.crafting.ingredient.BlueprintIngredient;
import net.silentchaos512.gear.crafting.recipe.ShapelessCompoundPartRecipe;
import net.silentchaos512.gear.item.CompoundPartItem;

import javax.annotation.Nullable;

/**
 * Finds which Silent Gear part a blueprint makes, and how many material units it needs, by reading
 * the normal Silent Gear part recipes. That way any blueprint (and any add-on's blueprint) works,
 * and the counts always match the crafting-table recipes.
 */
public final class BlueprintParts {
    public record PartInfo(CompoundPartItem partItem, int materialCount, int resultCount) {}

    private BlueprintParts() {}

    @Nullable
    public static PartInfo find(Level level, ItemStack blueprint) {
        if (blueprint.isEmpty()) return null;

        for (RecipeHolder<CraftingRecipe> holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!(holder.value() instanceof ShapelessCompoundPartRecipe recipe)) continue;

            boolean blueprintMatches = false;
            int materials = 0;
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.getCustomIngredient() instanceof BlueprintIngredient) {
                    if (ingredient.test(blueprint)) {
                        blueprintMatches = true;
                    }
                } else {
                    materials++;
                }
            }
            if (!blueprintMatches || materials <= 0) continue;

            ItemStack result = recipe.getResultItem(level.registryAccess());
            if (result.getItem() instanceof CompoundPartItem partItem) {
                // Silent Gear's own assemble() always makes a single part, so the forge does too
                return new PartInfo(partItem, materials, 1);
            }
        }
        return null;
    }

    /** How many materials Silent Gear's crafting recipe for this part uses. 0 if there is none. */
    public static int materialCountFor(Level level, CompoundPartItem part) {
        for (RecipeHolder<CraftingRecipe> holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!(holder.value() instanceof ShapelessCompoundPartRecipe recipe)) continue;
            if (recipe.getResultItem(level.registryAccess()).getItem() != part) continue;

            int materials = 0;
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (!(ingredient.getCustomIngredient() instanceof BlueprintIngredient)) materials++;
            }
            if (materials > 0) return materials;
        }
        return 0;
    }
}
