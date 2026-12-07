package io.github.rickygamer28.silentcrossroads.trait;

import com.mojang.serialization.MapCodec;
import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silentchaos512.gear.api.traits.TraitEffect;
import net.silentchaos512.gear.api.traits.TraitEffectType;
import net.silentchaos512.gear.setup.SgRegistries;

import java.util.function.Supplier;

/** Our trait effect types, used by the trait files in data/silentcrossroads/silentgear_traits. */
public final class SilentCrossroadsTraits {
    private static final DeferredRegister<TraitEffectType<?>> EFFECTS =
            DeferredRegister.create(SgRegistries.TRAIT_EFFECT_TYPE_KEY, SilentCrossroads.MOD_ID);

    public static final Supplier<TraitEffectType<ConditionalDamageEffect>> CONDITIONAL_DAMAGE = register(
            "conditional_damage", ConditionalDamageEffect.CODEC, ConditionalDamageEffect.STREAM_CODEC,
            "More damage while a condition holds or against some mobs");
    public static final Supplier<TraitEffectType<ConditionalRepairEffect>> CONDITIONAL_REPAIR = register(
            "conditional_repair", ConditionalRepairEffect.CODEC, ConditionalRepairEffect.STREAM_CODEC,
            "Repairs the gear over time while a condition holds");
    public static final Supplier<TraitEffectType<ConditionalWielderEffect>> CONDITIONAL_WIELDER_EFFECT = register(
            "conditional_wielder_effect", ConditionalWielderEffect.CODEC, ConditionalWielderEffect.STREAM_CODEC,
            "Gives a potion effect while a condition holds");
    public static final Supplier<TraitEffectType<DamageReductionEffect>> DAMAGE_REDUCTION = register(
            "damage_reduction", DamageReductionEffect.CODEC, DamageReductionEffect.STREAM_CODEC,
            "Armor takes less damage from some attackers, or can dodge");
    public static final Supplier<TraitEffectType<OnHitEffect>> ON_HIT = register(
            "on_hit", OnHitEffect.CODEC, OnHitEffect.STREAM_CODEC,
            "Life steal or pulling on hit");
    public static final Supplier<TraitEffectType<SecondWindEffect>> SECOND_WIND = register(
            "second_wind", SecondWindEffect.CODEC, SecondWindEffect.STREAM_CODEC,
            "Survive a lethal hit, with a cooldown");
    public static final Supplier<TraitEffectType<RevealEffect>> REVEAL = register(
            "reveal", RevealEffect.CODEC, RevealEffect.STREAM_CODEC,
            "Makes nearby mobs glow");
    public static final Supplier<TraitEffectType<ModHookEffect>> MOD_HOOK = register(
            "mod_hook", ModHookEffect.CODEC, ModHookEffect.STREAM_CODEC,
            "Hooks into another mod or a game event: energy, kills, mining, vis, Aureal, EMC and more");

    private SilentCrossroadsTraits() {}

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }

    private static <T extends TraitEffect> Supplier<TraitEffectType<T>> register(
            String name, MapCodec<T> codec, StreamCodec<RegistryFriendlyByteBuf, T> streamCodec, String description) {
        return EFFECTS.register(name, () -> new TraitEffectType<>(codec, streamCodec, description));
    }
}
