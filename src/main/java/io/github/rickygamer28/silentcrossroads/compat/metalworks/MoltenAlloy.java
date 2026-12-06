package io.github.rickygamer28.silentcrossroads.compat.metalworks;

import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.silentchaos512.gear.api.material.Material;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.setup.SgItems;
import net.silentchaos512.gear.setup.SgRegistries;
import net.silentchaos512.gear.setup.gear.PartTypes;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Molten alloy: one fluid for every Silent Gear alloy, with the mix stored on the fluid stack.
 * 90 mB is one ingot, like Productive Metalworks' molten metals.
 */
public final class MoltenAlloy {
    public static final int INGOT = 90;

    private MoltenAlloy() {}

    public static boolean is(FluidStack fluid) {
        return !fluid.isEmpty() && fluid.getFluid().isSame(MetalworksCompat.MOLTEN_ALLOY.get());
    }

    /** Molten alloy made of these materials. */
    public static FluidStack create(List<MaterialInstance> materials, int amount) {
        List<ResourceLocation> ids = new ArrayList<>();
        for (MaterialInstance material : materials) {
            ResourceLocation id = material.getId();
            if (id == null) throw new IllegalArgumentException("Material without an ID: " + material);
            ids.add(id);
        }
        return createFromIds(ids, amount);
    }

    /** Molten alloy made of these material IDs (any order, any multiple of the ratio). */
    public static FluidStack createFromIds(List<ResourceLocation> ids, int amount) {
        FluidStack stack = new FluidStack(MetalworksCompat.MOLTEN_ALLOY.get(), amount);
        stack.set(MetalworksCompat.ALLOY_MATERIALS.get(), normalize(ids));
        return stack;
    }

    /**
     * Same mix -> same list, so alloys made in the Gear Forge, the Metal Alloyer or a melted ingot all
     * merge in the Foundry: ratio reduced (4:2 -> 2:1), most common metal first, then by ID.
     */
    public static List<ResourceLocation> normalize(List<ResourceLocation> ids) {
        Map<ResourceLocation, Integer> counts = new LinkedHashMap<>();
        for (ResourceLocation id : ids) counts.merge(id, 1, Integer::sum);
        int gcd = 0;
        for (int c : counts.values()) gcd = gcd(gcd, c);
        if (gcd <= 0) return List.of();

        List<Map.Entry<ResourceLocation, Integer>> entries = new ArrayList<>(counts.entrySet());
        entries.sort((a, b) -> a.getValue().equals(b.getValue())
                ? a.getKey().toString().compareTo(b.getKey().toString())
                : b.getValue() - a.getValue());

        List<ResourceLocation> out = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Integer> e : entries) {
            for (int i = 0; i < e.getValue() / gcd; i++) out.add(e.getKey());
        }
        return List.copyOf(out);
    }

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    public static List<ResourceLocation> materialIds(FluidStack fluid) {
        if (!is(fluid)) return List.of();
        List<ResourceLocation> ids = fluid.get(MetalworksCompat.ALLOY_MATERIALS.get());
        return ids != null ? ids : List.of();
    }

    /** The individual metals, one entry per part of the ratio. Null if a material no longer exists. */
    @Nullable
    public static List<MaterialInstance> materials(FluidStack fluid) {
        List<ResourceLocation> ids = materialIds(fluid);
        if (ids.isEmpty()) return null;
        List<MaterialInstance> list = new ArrayList<>();
        for (ResourceLocation id : ids) {
            if (SgRegistries.MATERIAL.get(id) == null) return null;
            list.add(MaterialInstance.of(DataResource.material(id)));
        }
        return list;
    }

    /** An alloy ingot holding this mix, or empty if the fluid has no mix. */
    public static ItemStack alloyIngot(FluidStack fluid, int count) {
        List<MaterialInstance> list = materials(fluid);
        if (list == null) return ItemStack.EMPTY;
        try {
            return SgItems.ALLOY_INGOT.get().create(list, count);
        } catch (Exception e) {
            SilentCrossroads.LOGGER.warn("Could not make an alloy ingot from {}", list, e);
            return ItemStack.EMPTY;
        }
    }

    /** The Silent Gear alloy material this fluid stands for, as used to build parts. */
    @Nullable
    public static MaterialInstance material(FluidStack fluid) {
        ItemStack ingot = alloyIngot(fluid, 1);
        return ingot.isEmpty() ? null : MaterialInstance.from(ingot);
    }

    /** "Iron-Copper", in ratio order, each metal once. */
    public static Component mixName(FluidStack fluid) {
        Map<ResourceLocation, Integer> counts = new LinkedHashMap<>();
        for (ResourceLocation id : materialIds(fluid)) counts.merge(id, 1, Integer::sum);

        var out = Component.empty();
        boolean first = true;
        for (ResourceLocation id : counts.keySet()) {
            if (!first) out.append("-");
            first = false;
            Material material = SgRegistries.MATERIAL.get(id);
            if (material != null) {
                out.append(MaterialInstance.of(DataResource.material(id)).getDisplayName(PartTypes.MAIN.get(), ItemStack.EMPTY));
            } else {
                out.append(id.getPath());
            }
        }
        return out;
    }

    /** "2:1" */
    public static String ratio(FluidStack fluid) {
        Map<ResourceLocation, Integer> counts = new LinkedHashMap<>();
        for (ResourceLocation id : materialIds(fluid)) counts.merge(id, 1, Integer::sum);
        StringBuilder sb = new StringBuilder();
        for (int c : counts.values()) {
            if (!sb.isEmpty()) sb.append(':');
            sb.append(c);
        }
        return sb.toString();
    }
}
