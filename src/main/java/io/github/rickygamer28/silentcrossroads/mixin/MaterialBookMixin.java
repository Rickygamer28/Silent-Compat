package io.github.rickygamer28.silentcrossroads.mixin;

import io.github.rickygamer28.silentcrossroads.compat.addons.MaterialVisibility;
import net.silentchaos512.gear.api.material.Material;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Comparator;
import java.util.List;

/** Leaves materials whose items don't exist in this pack out of Silent Gear's material book. */
@Mixin(targets = "net.silentchaos512.gear.client.gui.book.MaterialListBookScreen", remap = false)
public abstract class MaterialBookMixin {
    @ModifyVariable(method = "createPages", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private static List<Material> silentcrossroads$hideUnavailable(List<Material> materials) {
        return MaterialVisibility.filter(materials);
    }
}
