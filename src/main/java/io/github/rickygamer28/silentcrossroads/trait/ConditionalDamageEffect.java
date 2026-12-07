package io.github.rickygamer28.silentcrossroads.trait;

import io.github.rickygamer28.silentcrossroads.Config;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.silentchaos512.gear.api.traits.TraitActionContext;
import net.silentchaos512.gear.api.traits.TraitEffect;
import net.silentchaos512.gear.api.traits.TraitEffectType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * More damage while a condition holds: at night, in water, against a tag of mobs, and so on.
 * bonus_per_level is a fraction (0.1 = +10%). per_armor_point scales the bonus by the target's armor, capped at max_bonus.
 */
public class ConditionalDamageEffect extends TraitEffect {
    public static final MapCodec<ConditionalDamageEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.FLOAT.fieldOf("bonus_per_level").forGetter(e -> e.bonus),
            Condition.CODEC.optionalFieldOf("condition", Condition.ALWAYS).forGetter(e -> e.condition),
            TagKey.codec(Registries.ENTITY_TYPE).optionalFieldOf("target_tag").forGetter(e -> e.targetTag),
            Codec.BOOL.optionalFieldOf("target_in_water", false).forGetter(e -> e.targetInWater),
            Codec.BOOL.optionalFieldOf("per_armor_point", false).forGetter(e -> e.perArmorPoint),
            Codec.FLOAT.optionalFieldOf("max_bonus", 10f).forGetter(e -> e.maxBonus)
    ).apply(i, ConditionalDamageEffect::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConditionalDamageEffect> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

    private final float bonus;
    private final Condition condition;
    private final Optional<TagKey<EntityType<?>>> targetTag;
    private final boolean targetInWater;
    private final boolean perArmorPoint;
    private final float maxBonus;

    public ConditionalDamageEffect(float bonus, Condition condition, Optional<TagKey<EntityType<?>>> targetTag,
                                   boolean targetInWater, boolean perArmorPoint, float maxBonus) {
        this.bonus = bonus;
        this.condition = condition;
        this.targetTag = targetTag;
        this.targetInWater = targetInWater;
        this.perArmorPoint = perArmorPoint;
        this.maxBonus = maxBonus;
    }

    @Override
    public TraitEffectType<?> type() {
        return SilentCrossroadsTraits.CONDITIONAL_DAMAGE.get();
    }

    @Override
    public float onAttackEntity(TraitActionContext context, LivingEntity target, float baseValue) {
        if (context.player() == null || Config.disabled(this)) return baseValue;
        if (targetTag.isPresent() && !target.getType().is(targetTag.get())) return baseValue;
        if (targetInWater && !target.isInWaterOrBubble()) return baseValue;
        float strength = condition.strength(context.player());
        if (strength <= 0f) return baseValue;
        float extra = bonus * context.traitLevel() * strength * (float) Config.get(Config.DAMAGE_BONUS);
        if (perArmorPoint) extra *= target.getArmorValue();
        return baseValue * (1f + Math.min(extra, maxBonus));
    }

    @Override
    public Collection<String> getExtraWikiLines() {
        return List.of("  - +" + Math.round(bonus * 100) + "% damage per level (" + condition.kind().getSerializedName() + ")");
    }
}
