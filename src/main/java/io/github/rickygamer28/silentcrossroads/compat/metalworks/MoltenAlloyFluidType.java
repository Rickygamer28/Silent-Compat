package io.github.rickygamer28.silentcrossroads.compat.metalworks;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

public class MoltenAlloyFluidType extends FluidType {
    public MoltenAlloyFluidType() {
        super(FluidType.Properties.create()
                .descriptionId("fluid_type.silentcrossroads.molten_alloy")
                .lightLevel(12)
                .density(3000)
                .viscosity(6000)
                .temperature(1300)
                .canSwim(false)
                .canDrown(false)
                .canPushEntity(false));
    }

    /** "Molten Iron-Copper Alloy (2:1)" */
    @Override
    public Component getDescription(FluidStack stack) {
        if (MoltenAlloy.materialIds(stack).isEmpty()) {
            return super.getDescription(stack);
        }
        try {
            return Component.translatable("fluid_type.silentcrossroads.molten_alloy.named", MoltenAlloy.mixName(stack), MoltenAlloy.ratio(stack));
        } catch (Exception e) {
            return super.getDescription(stack);
        }
    }
}
