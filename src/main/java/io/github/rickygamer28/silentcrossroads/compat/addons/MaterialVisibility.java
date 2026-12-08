package io.github.rickygamer28.silentcrossroads.compat.addons;

import io.github.rickygamer28.silentcrossroads.Config;
import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import net.silentchaos512.gear.api.material.Material;
import net.silentchaos512.gear.gear.material.AbstractMaterial;

import java.util.List;

/**
 * Many Silent Gear materials (ours and other add-ons') are made from items of mods that may not be installed. Their
 * ingredient is then empty and the material can never be made, so the material book leaves them out.
 */
public final class MaterialVisibility {
    private MaterialVisibility() {}

    public static List<Material> filter(List<Material> materials) {
        if (!Config.get(Config.HIDE_UNAVAILABLE_MATERIALS)) return materials;
        try {
            return materials.stream().filter(MaterialVisibility::available).toList();
        } catch (RuntimeException e) {
            SilentCrossroads.LOGGER.warn("Could not filter the material book", e);
            return materials;
        }
    }

    private static boolean available(Material material) {
        // compound and custom materials, and ones with part substitutes, are always shown
        if (!material.isSimple() || material.hasPartSubstitutes() || !(material instanceof AbstractMaterial simple)) {
            return true;
        }
        return simple.getIngredient().getItems().length > 0;
    }
}
