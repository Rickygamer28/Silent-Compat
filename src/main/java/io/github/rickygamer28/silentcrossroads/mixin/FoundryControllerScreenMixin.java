package io.github.rickygamer28.silentcrossroads.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import io.github.rickygamer28.silentcrossroads.compat.metalworks.MoltenAlloy;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Foundry screen names fluids by their type only, so every molten alloy would read "Molten Alloy".
 * Show the full name instead, e.g. "Molten Iron-Copper Alloy (2:1)".
 */
@Mixin(targets = "cy.jdkdigital.productivemetalworks.client.screen.FoundryControllerScreen", remap = false)
public abstract class FoundryControllerScreenMixin {
    // ordinal 1: the tank tooltip (ordinal 0 is the fuel tank)
    @WrapOperation(method = "renderLabels",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
                    ordinal = 1),
            remap = false)
    private MutableComponent silentcrossroads$alloyName(String key, Operation<MutableComponent> original, @Local FluidStack fluidStack) {
        if (SilentCrossroads.metalworksLoaded && MoltenAlloy.is(fluidStack)) {
            return fluidStack.getHoverName().copy();
        }
        return original.call(key);
    }
}
