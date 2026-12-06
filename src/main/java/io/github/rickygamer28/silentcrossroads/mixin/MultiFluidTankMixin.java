package io.github.rickygamer28.silentcrossroads.mixin;

import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import io.github.rickygamer28.silentcrossroads.compat.metalworks.MoltenAlloy;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * The Foundry's tank (ProductiveLib's MultiFluidTank) hands out drained fluid without its data components.
 * Molten alloy keeps its metal mix in a component, so without this the mix would be lost on the way from
 * the Foundry to a casting table. Only molten alloy is touched.
 */
@Mixin(targets = "cy.jdkdigital.productivelib.util.MultiFluidTank", remap = false)
public abstract class MultiFluidTankMixin {
    @Shadow(remap = false)
    @Final
    protected List<FluidStack> fluids;

    @Unique
    private FluidStack silentcrossroads$draining = FluidStack.EMPTY;

    @Inject(method = "drain(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/neoforged/neoforge/fluids/FluidStack;",
            at = @At("RETURN"), cancellable = true, remap = false)
    private void silentcrossroads$keepAlloyOnDrain(FluidStack request, IFluidHandler.FluidAction action, CallbackInfoReturnable<FluidStack> cir) {
        if (!SilentCrossroads.metalworksLoaded) return;
        FluidStack result = cir.getReturnValue();
        // The tank only drains a stack whose fluid and components match the request
        if (!result.isEmpty() && MoltenAlloy.is(request) && result.getFluid().isSame(request.getFluid())) {
            cir.setReturnValue(request.copyWithAmount(result.getAmount()));
        }
    }

    @Inject(method = "drain(ILnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/neoforged/neoforge/fluids/FluidStack;",
            at = @At("HEAD"), remap = false)
    private void silentcrossroads$rememberFirst(int maxDrain, IFluidHandler.FluidAction action, CallbackInfoReturnable<FluidStack> cir) {
        silentcrossroads$draining = FluidStack.EMPTY;
        if (!SilentCrossroads.metalworksLoaded) return;
        for (FluidStack fluid : fluids) {
            if (!fluid.isEmpty()) {
                silentcrossroads$draining = fluid.copy();
                break;
            }
        }
    }

    @Inject(method = "drain(ILnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/neoforged/neoforge/fluids/FluidStack;",
            at = @At("RETURN"), cancellable = true, remap = false)
    private void silentcrossroads$keepAlloyOnDrainAmount(int maxDrain, IFluidHandler.FluidAction action, CallbackInfoReturnable<FluidStack> cir) {
        FluidStack result = cir.getReturnValue();
        FluidStack source = silentcrossroads$draining;
        silentcrossroads$draining = FluidStack.EMPTY;
        if (!result.isEmpty() && MoltenAlloy.is(source) && result.getFluid().isSame(source.getFluid())) {
            cir.setReturnValue(source.copyWithAmount(result.getAmount()));
        }
    }
}
