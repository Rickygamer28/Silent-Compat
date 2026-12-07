package io.github.rickygamer28.silentcrossroads.trait;

import io.github.rickygamer28.silentcrossroads.Config;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.traits.TraitEffect;
import net.silentchaos512.gear.api.traits.TraitEffectType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Armor: less damage from a tag of attackers (a boss and its minions), from projectiles or from all hits.
 * Called once per armor piece that has the trait, so a full set gets four times reduction_per_level.
 * dodge_chance_per_level instead gives a chance per piece to ignore the hit completely.
 */
public class DamageReductionEffect extends TraitEffect {
    public static final MapCodec<DamageReductionEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.FLOAT.optionalFieldOf("reduction_per_level", 0f).forGetter(e -> e.reduction),
            Codec.FLOAT.optionalFieldOf("dodge_chance_per_level", 0f).forGetter(e -> e.dodgeChance),
            TagKey.codec(Registries.ENTITY_TYPE).optionalFieldOf("attacker_tag").forGetter(e -> e.attackerTag),
            Codec.BOOL.optionalFieldOf("projectiles_only", false).forGetter(e -> e.projectilesOnly),
            Codec.BOOL.optionalFieldOf("melee_only", false).forGetter(e -> e.meleeOnly)
    ).apply(i, DamageReductionEffect::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, DamageReductionEffect> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

    private final float reduction;
    private final float dodgeChance;
    private final Optional<TagKey<EntityType<?>>> attackerTag;
    private final boolean projectilesOnly;
    private final boolean meleeOnly;

    public DamageReductionEffect(float reduction, float dodgeChance, Optional<TagKey<EntityType<?>>> attackerTag,
                                 boolean projectilesOnly, boolean meleeOnly) {
        this.reduction = reduction;
        this.dodgeChance = dodgeChance;
        this.attackerTag = attackerTag;
        this.projectilesOnly = projectilesOnly;
        this.meleeOnly = meleeOnly;
    }

    @Override
    public TraitEffectType<?> type() {
        return SilentCrossroadsTraits.DAMAGE_REDUCTION.get();
    }

    @Override
    public float onEntityIncomingDamage(ItemStack armor, int traitLevel, LivingEntity target, DamageSource source,
                                        float amount, float originalAmount) {
        if (Config.disabled(this)) return amount;
        if (projectilesOnly && !source.is(DamageTypeTags.IS_PROJECTILE)) return amount;
        if (meleeOnly && (source.getDirectEntity() == null || source.getDirectEntity() != source.getEntity())) return amount;
        if (attackerTag.isPresent()) {
            Entity attacker = source.getEntity();
            if (attacker == null || !attacker.getType().is(attackerTag.get())) return amount;
        }
        float mult = (float) Config.get(Config.DAMAGE_REDUCTION);
        if (dodgeChance > 0f && target.getRandom().nextFloat() < dodgeChance * traitLevel * mult) return 0f;
        if (reduction > 0f) return amount * Math.max(0f, 1f - reduction * traitLevel * mult);
        return amount;
    }

    @Override
    public Collection<String> getExtraWikiLines() {
        return List.of("  - " + Math.round(reduction * 100) + "% less damage per level and piece");
    }
}
