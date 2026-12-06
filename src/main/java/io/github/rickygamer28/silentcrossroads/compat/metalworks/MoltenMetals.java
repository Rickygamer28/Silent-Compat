package io.github.rickygamer28.silentcrossroads.compat.metalworks;

import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Molten versions of other mods' metals, so they can be melted and cast in the Productive Metalworks
 * Foundry like Silent Gear's own metals. Melting and casting recipes are data (recipe/melting, recipe/casting).
 */
public final class MoltenMetals {
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, SilentCrossroads.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, SilentCrossroads.MOD_ID);

    public static final List<Metal> ALL = new ArrayList<>();

    public static final Metal FIERY = metal("fiery", 0xFFF08A1C, 15, 1300);
    public static final Metal IRONWOOD = metal("ironwood", 0xFF8C7A55, 6, 900);
    public static final Metal KNIGHTMETAL = metal("knightmetal", 0xFFC9D6A3, 8, 1100);
    public static final Metal STEELEAF = metal("steeleaf", 0xFF5FA33A, 6, 700);
    public static final Metal IGNITIUM = metal("ignitium", 0xFFFFB52E, 15, 1500);
    public static final Metal WITHERITE = metal("witherite", 0xFF4A3A5C, 8, 1400);

    /** One molten metal: its fluid type, still and flowing fluids, and its colour for rendering. */
    public record Metal(String name, int color,
                        DeferredHolder<FluidType, FluidType> type,
                        DeferredHolder<Fluid, BaseFlowingFluid.Source> source,
                        DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing) {
    }

    private MoltenMetals() {}

    private static Metal metal(String name, int color, int light, int temperature) {
        String id = "molten_" + name;
        DeferredHolder<FluidType, FluidType> type = FLUID_TYPES.register(id, () -> new FluidType(FluidType.Properties.create()
                .descriptionId("fluid_type." + SilentCrossroads.MOD_ID + "." + id)
                .lightLevel(light)
                .density(3000)
                .viscosity(6000)
                .temperature(temperature)
                .canSwim(false)
                .canDrown(false)
                .canPushEntity(false)));

        // The two fluids point at each other, so the properties are built lazily
        Holder holder = new Holder();
        DeferredHolder<Fluid, BaseFlowingFluid.Source> source = FLUIDS.register(id, () -> new BaseFlowingFluid.Source(holder.properties()));
        DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing = FLUIDS.register("flowing_" + id, () -> new BaseFlowingFluid.Flowing(holder.properties()));
        holder.type = type;
        holder.source = source;
        holder.flowing = flowing;

        Metal metal = new Metal(name, color, type, source, flowing);
        ALL.add(metal);
        return metal;
    }

    private static final class Holder {
        DeferredHolder<FluidType, FluidType> type;
        DeferredHolder<Fluid, BaseFlowingFluid.Source> source;
        DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing;

        BaseFlowingFluid.Properties properties() {
            return new BaseFlowingFluid.Properties(type, source, flowing);
        }
    }

    public static void register(IEventBus modBus) {
        FLUID_TYPES.register(modBus);
        FLUIDS.register(modBus);
    }
}
