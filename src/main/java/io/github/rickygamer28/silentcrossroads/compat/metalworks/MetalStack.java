package io.github.rickygamer28.silentcrossroads.compat.metalworks;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

/**
 * Some molten metal plus what the screen needs to show it: the Silent Gear material name and how many
 * mB make one ingot.
 */
public final class MetalStack {
    public final FluidStack fluid;
    public final int unit;
    public final Component name;

    public MetalStack(FluidStack fluid, int unit, Component name) {
        this.fluid = fluid;
        this.unit = Math.max(1, unit);
        this.name = name;
    }

    public int ingots() {
        return fluid.getAmount() / unit;
    }

    public boolean sameAs(MetalStack other) {
        return FluidStack.isSameFluidSameComponents(fluid, other.fluid) && fluid.getAmount() == other.fluid.getAmount();
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Fluid", fluid.saveOptional(registries));
        tag.putInt("Unit", unit);
        writeComponent(tag, "Name", name, registries);
        return tag;
    }

    public static MetalStack load(CompoundTag tag, HolderLookup.Provider registries) {
        FluidStack fluid = FluidStack.parseOptional(registries, tag.getCompound("Fluid"));
        Component name = readComponent(tag, "Name", registries);
        return new MetalStack(fluid, tag.getInt("Unit"), name != null ? name : fluid.getHoverName());
    }

    public static ListTag saveList(List<MetalStack> list, HolderLookup.Provider registries) {
        ListTag out = new ListTag();
        for (MetalStack stack : list) out.add(stack.save(registries));
        return out;
    }

    public static void loadList(ListTag tag, List<MetalStack> into, HolderLookup.Provider registries) {
        into.clear();
        for (int i = 0; i < tag.size(); i++) {
            MetalStack stack = load(tag.getCompound(i), registries);
            if (!stack.fluid.isEmpty()) into.add(stack);
        }
    }

    public static void writeComponent(CompoundTag tag, String key, Component component, HolderLookup.Provider registries) {
        ComponentSerialization.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), component)
                .result()
                .ifPresent(t -> tag.put(key, t));
    }

    public static Component readComponent(CompoundTag tag, String key, HolderLookup.Provider registries) {
        if (!tag.contains(key)) return null;
        Tag raw = tag.get(key);
        return ComponentSerialization.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), raw)
                .result()
                .orElse(null);
    }
}
