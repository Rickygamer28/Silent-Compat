package io.github.rickygamer28.silentcrossroads.compat.metalworks;

import cy.jdkdigital.productivemetalworks.util.FluidHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.silentchaos512.gear.api.part.MaterialGrade;
import net.silentchaos512.gear.setup.gear.MaterialModifiers;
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
        NeoForge.EVENT_BUS.addListener(GearForgeClient::onTooltip);
    }

    /** Warn that a graded or starcharged material loses that when melted in a Foundry. */
    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;
        try {
            boolean graded = MaterialModifiers.GRADE.get().readModifier(stack)
                    .map(mod -> mod.grade() != MaterialGrade.NONE)
                    .orElse(false);
            boolean charged = MaterialModifiers.STARCHARGED.get().checkLevel(stack) > 0;
            if (!graded && !charged) return;

            Level level = Minecraft.getInstance().level;
            if (level == null) return;
            boolean melts = AlloyMelting.isAlloyIngot(stack)
                    ? !AlloyMelting.moltenFor(level, stack).isEmpty()
                    : FluidHelper.itemToFluid(level, stack) != null;
            if (!melts) return;

            String what = graded && charged ? "both" : graded ? "grade" : "charge";
            event.getToolTip().add(Component.translatable("tooltip.silentcrossroads.melt_warning." + what).withStyle(ChatFormatting.RED));
            event.getToolTip().add(Component.translatable("tooltip.silentcrossroads.melt_warning.hint").withStyle(ChatFormatting.DARK_GRAY));
        } catch (Exception ignored) {
            // A tooltip is never worth a crash
        }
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

        for (MoltenMetals.Metal metal : MoltenMetals.ALL) {
            final int color = metal.color();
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
                    return color;
                }
            }, metal.type().get());
        }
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
