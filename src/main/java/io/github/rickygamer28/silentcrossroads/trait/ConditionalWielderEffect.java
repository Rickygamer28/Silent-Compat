package io.github.rickygamer28.silentcrossroads.trait;

import io.github.rickygamer28.silentcrossroads.Config;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.silentchaos512.gear.api.traits.TraitActionContext;
import net.silentchaos512.gear.api.traits.TraitEffect;
import net.silentchaos512.gear.api.traits.TraitEffectType;

import java.util.Collection;
import java.util.List;

/**
 * A potion effect on the player while the gear is held or worn and a condition holds (Slow Falling while sneaking at
 * night, Haste under the stars...). The effect level rises with the trait level when scale_amplifier is on.
 */
public class ConditionalWielderEffect extends TraitEffect {
    public static final MapCodec<ConditionalWielderEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BuiltInRegistries.MOB_EFFECT.holderByNameCodec().fieldOf("effect").forGetter(e -> e.effect),
            Codec.INT.optionalFieldOf("amplifier", 0).forGetter(e -> e.amplifier),
            Codec.BOOL.optionalFieldOf("scale_amplifier", false).forGetter(e -> e.scaleAmplifier),
            Condition.CODEC.optionalFieldOf("condition", Condition.ALWAYS).forGetter(e -> e.condition)
    ).apply(i, ConditionalWielderEffect::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConditionalWielderEffect> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

    private final Holder<MobEffect> effect;
    private final int amplifier;
    private final boolean scaleAmplifier;
    private final Condition condition;

    public ConditionalWielderEffect(Holder<MobEffect> effect, int amplifier, boolean scaleAmplifier, Condition condition) {
        this.effect = effect;
        this.amplifier = amplifier;
        this.scaleAmplifier = scaleAmplifier;
        this.condition = condition;
    }

    @Override
    public TraitEffectType<?> type() {
        return SilentCrossroadsTraits.CONDITIONAL_WIELDER_EFFECT.get();
    }

    @Override
    public void onUpdate(TraitActionContext context, boolean isEquipped) {
        Player player = context.player();
        if (player == null || player.level().isClientSide || player.tickCount % 20 != 0) return;
        if (!TraitScan.equipped(player, context.gear(), isEquipped)) return;
        if (condition.strength(player) <= 0f || Config.disabled(this)) return;
        int amp = amplifier + (scaleAmplifier ? context.traitLevel() - 1 : 0);
        player.addEffect(new MobEffectInstance(effect, 50, amp, true, false, true));
    }

    @Override
    public Collection<String> getExtraWikiLines() {
        return List.of("  - " + effect.getRegisteredName() + " while " + condition.kind().getSerializedName());
    }
}
