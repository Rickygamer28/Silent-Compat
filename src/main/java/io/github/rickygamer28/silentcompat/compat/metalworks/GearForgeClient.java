package io.github.rickygamer28.silentcompat.compat.metalworks;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.silentchaos512.gear.setup.SgItems;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Client-only setup. Only loaded on the physical client. */
public final class GearForgeClient {
    /** Productive Metalworks' molten metal textures are grey and tinted per fluid, so molten alloy reuses them. */
    private static final ResourceLocation STILL = ResourceLocation.fromNamespaceAndPath(MetalworksCompat.METALWORKS_ID, "block/fluid/molten_metal");
    private static final ResourceLocation FLOWING = ResourceLocation.fromNamespaceAndPath(MetalworksCompat.METALWORKS_ID, "block/fluid/molten_metal_flow");
    private static final Map<List<ResourceLocation>, Integer> COLORS = new HashMap<>();

    private GearForgeClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(GearForgeClient::registerScreens);
        modBus.addListener(GearForgeClient::registerClientExtensions);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(MetalworksCompat.GEAR_FORGE_MENU.get(), GearForgeScreen::new);
    }

    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return STILL;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return FLOWING;
            }

            @Override
            public int getTintColor() {
                return 0xFFE08850;
            }

            @Override
            public int getTintColor(FluidStack stack) {
                return alloyColor(stack);
            }
        }, MetalworksCompat.MOLTEN_ALLOY_TYPE.get());
    }

    /** The colour Silent Gear gives an alloy ingot of this mix. */
    private static int alloyColor(FluidStack stack) {
        List<ResourceLocation> ids = MoltenAlloy.materialIds(stack);
        if (ids.isEmpty()) return 0xFFE08850;
        return COLORS.computeIfAbsent(ids, k -> {
            try {
                ItemStack ingot = MoltenAlloy.alloyIngot(stack, 1);
                if (ingot.isEmpty()) return 0xFFE08850;
                return 0xFF000000 | SgItems.ALLOY_INGOT.get().getColor(ingot, 0);
            } catch (Exception e) {
                return 0xFFE08850;
            }
        });
    }
}
