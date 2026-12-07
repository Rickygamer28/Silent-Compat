package io.github.rickygamer28.silentcrossroads.trait;

import io.github.rickygamer28.silentcrossroads.Config;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.traits.TraitEffect;
import net.silentchaos512.gear.api.traits.TraitInstance;
import net.silentchaos512.gear.util.GearHelper;
import net.silentchaos512.gear.util.TraitHelper;

import java.util.ArrayList;
import java.util.List;

/** Finds our {@link ModHookEffect}s on gear, for the traits that work through game events. */
public final class TraitScan {
    public record Found(ModHookEffect effect, int level, ItemStack gear) {
        public float value() {
            return effect.value() * level;
        }
    }

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET};

    private TraitScan() {}

    public static List<Found> find(ItemStack stack, ModHookEffect.Hook hook) {
        List<Found> out = new ArrayList<>();
        if (stack.isEmpty() || !GearHelper.isGear(stack)) return out;
        for (TraitInstance instance : TraitHelper.getTraits(stack)) {
            if (!instance.isValid()) continue;
            for (TraitEffect effect : instance.getTrait().getEffects()) {
                if (effect instanceof ModHookEffect hookEffect && hookEffect.hook() == hook && !Config.disabled(effect)) {
                    out.add(new Found(hookEffect, instance.getLevel(), stack));
                }
            }
        }
        return out;
    }

    /** Main hand only: weapons and tools. */
    public static List<Found> held(LivingEntity entity, ModHookEffect.Hook hook) {
        return find(entity.getMainHandItem(), hook);
    }

    /** Both hands and armor. */
    public static List<Found> equipped(LivingEntity entity, ModHookEffect.Hook hook) {
        List<Found> out = new ArrayList<>(find(entity.getMainHandItem(), hook));
        out.addAll(find(entity.getOffhandItem(), hook));
        for (EquipmentSlot slot : ARMOR) {
            out.addAll(find(entity.getItemBySlot(slot), hook));
        }
        return out;
    }

    /**
     * Whether the gear is in a hand or an armor slot. Silent Gear's own isEquipped flag depends on the slot number
     * the game passes when ticking the inventory, so this also checks the slots directly.
     */
    public static boolean equipped(LivingEntity entity, ItemStack gear, boolean isEquipped) {
        if (isEquipped) return true;
        if (entity.getMainHandItem() == gear || entity.getOffhandItem() == gear) return true;
        for (EquipmentSlot slot : ARMOR) {
            if (entity.getItemBySlot(slot) == gear) return true;
        }
        return false;
    }

    public static float total(List<Found> found) {
        float sum = 0f;
        for (Found f : found) sum += f.value();
        return sum;
    }
}
