package io.github.rickygamer28.silentcrossroads.trait;

import io.github.rickygamer28.silentcrossroads.Config;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.silentchaos512.gear.api.traits.TraitActionContext;
import net.silentchaos512.gear.api.traits.TraitEffect;
import net.silentchaos512.gear.api.traits.TraitEffectType;

import java.util.Collection;
import java.util.List;

/** While held or worn and a condition holds (sneaking, underwater...), mobs within range glow. Range grows per level. */
public class RevealEffect extends TraitEffect {
    public static final MapCodec<RevealEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.FLOAT.fieldOf("range_per_level").forGetter(e -> e.range),
            Condition.CODEC.optionalFieldOf("condition", Condition.ALWAYS).forGetter(e -> e.condition)
    ).apply(i, RevealEffect::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, RevealEffect> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

    private final float range;
    private final Condition condition;

    public RevealEffect(float range, Condition condition) {
        this.range = range;
        this.condition = condition;
    }

    @Override
    public TraitEffectType<?> type() {
        return SilentCrossroadsTraits.REVEAL.get();
    }

    @Override
    public void onUpdate(TraitActionContext context, boolean isEquipped) {
        Player player = context.player();
        if (player == null || player.level().isClientSide || player.tickCount % 40 != 0) return;
        if (!TraitScan.equipped(player, context.gear(), isEquipped)) return;
        if (condition.strength(player) <= 0f || Config.disabled(this)) return;
        double r = range * context.traitLevel();
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(r))) {
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50, 0, true, false));
        }
    }

    @Override
    public Collection<String> getExtraWikiLines() {
        return List.of("  - Mobs within " + range + " blocks per level glow (" + condition.kind().getSerializedName() + ")");
    }
}
