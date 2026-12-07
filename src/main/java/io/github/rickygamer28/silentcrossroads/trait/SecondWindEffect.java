package io.github.rickygamer28.silentcrossroads.trait;

import io.github.rickygamer28.silentcrossroads.Config;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.traits.TraitEffect;
import net.silentchaos512.gear.api.traits.TraitEffectType;

import java.util.Collection;
import java.util.List;

/** Armor: a hit that would kill you leaves you at half a heart instead, then waits cooldown_seconds before it works again. */
public class SecondWindEffect extends TraitEffect {
    public static final MapCodec<SecondWindEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("cooldown_seconds").forGetter(e -> e.cooldown)
    ).apply(i, SecondWindEffect::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SecondWindEffect> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());
    private static final String KEY = "silentcrossroads_second_wind";

    private final int cooldown;

    public SecondWindEffect(int cooldown) {
        this.cooldown = cooldown;
    }

    @Override
    public TraitEffectType<?> type() {
        return SilentCrossroadsTraits.SECOND_WIND.get();
    }

    @Override
    public float onEntityIncomingDamage(ItemStack armor, int traitLevel, LivingEntity target, DamageSource source,
                                        float amount, float originalAmount) {
        if (target.level().isClientSide || amount < target.getHealth() || Config.disabled(this)) return amount;
        CompoundTag data = target.getPersistentData();
        long now = target.level().getGameTime();
        if (now - data.getLong(KEY) < (long) (cooldown * 20L * Config.get(Config.SECOND_WIND_COOLDOWN)) && data.contains(KEY)) return amount;
        data.putLong(KEY, now);
        return Math.max(0f, target.getHealth() - 1f);
    }

    @Override
    public Collection<String> getExtraWikiLines() {
        return List.of("  - Survive a lethal hit once every " + cooldown + " seconds");
    }
}
