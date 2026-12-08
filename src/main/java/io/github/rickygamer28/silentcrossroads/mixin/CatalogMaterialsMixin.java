package io.github.rickygamer28.silentcrossroads.mixin;

import io.github.rickygamer28.silentcrossroads.compat.addons.MaterialVisibility;
import net.silentchaos512.gear.api.material.Material;
import net.silentchaos512.gear.gear.material.MaterialManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/** Silent Gear Catalog lists every material too; leave out the ones whose items don't exist in this pack. */
@Pseudo
@Mixin(targets = "com.drowningfish233.silentgearcatalog.client.gui.catalog.CatalogDataBuilder", remap = false)
public abstract class CatalogMaterialsMixin {
    @Redirect(method = "buildMaterials", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/silentchaos512/gear/gear/material/MaterialManager;getValues(Z)Ljava/util/List;"))
    private static List<Material> silentcrossroads$hideUnavailable(MaterialManager manager, boolean includeChildren) {
        return MaterialVisibility.filter(manager.getValues(includeChildren));
    }
}
