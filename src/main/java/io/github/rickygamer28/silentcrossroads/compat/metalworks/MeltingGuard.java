package io.github.rickygamer28.silentcrossroads.compat.metalworks;

import cy.jdkdigital.productivemetalworks.common.datamap.FuelMap;
import cy.jdkdigital.productivemetalworks.recipe.ItemMeltingRecipe;
import cy.jdkdigital.productivemetalworks.registry.MetalworksRegistrator;
import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes sure our metals only melt once the Foundry is hot enough.
 * <p>
 * Productive Metalworks keeps a cache of melting lookups, and other mods or packs (JAOPCA, All the Ores,
 * KubeJS scripts and so on) can add their own melting recipes for the same ingots at a lower temperature.
 * Whatever recipe the lookup returns, an item that one of our recipes melts needs at least our temperature.
 */
public final class MeltingGuard {
    /** Productive Metalworks asks with a fake 100000-degree fuel when it maps items to fluids. */
    private static final int PROBE_TEMPERATURE = 100000;
    private static final int NONE = -1;

    private static WeakReference<RecipeManager> lastManager = new WeakReference<>(null);
    private static final Map<Item, Integer> REQUIRED = new ConcurrentHashMap<>();

    private MeltingGuard() {}

    /** True if this recipe should not melt the item with this fuel. */
    public static boolean tooCold(Level level, ItemStack item, RecipeHolder<ItemMeltingRecipe> recipe, FuelMap fuel) {
        if (level == null || item.isEmpty() || fuel == null || fuel.temperature() >= PROBE_TEMPERATURE) return false;
        int temperature = fuel.temperature();
        if (temperature < recipe.value().minTemperature) return true;
        int ours = requiredTemperature(level, item);
        return ours != NONE && temperature < ours;
    }

    /** The lowest temperature any of our own melting recipes needs for this item, or -1 if we don't melt it. */
    private static int requiredTemperature(Level level, ItemStack item) {
        RecipeManager manager = level.getRecipeManager();
        if (lastManager.get() != manager) {
            REQUIRED.clear();
            lastManager = new WeakReference<>(manager);
        }
        return REQUIRED.computeIfAbsent(item.getItem(), i -> {
            int min = NONE;
            for (RecipeHolder<ItemMeltingRecipe> holder : manager.getAllRecipesFor(MetalworksRegistrator.ITEM_MELTING_TYPE.get())) {
                if (!holder.id().getNamespace().equals(SilentCrossroads.MOD_ID)) continue;
                ItemMeltingRecipe recipe = holder.value();
                if (!recipe.item.test(item)) continue;
                if (min == NONE || recipe.minTemperature < min) min = recipe.minTemperature;
            }
            return min;
        });
    }
}
