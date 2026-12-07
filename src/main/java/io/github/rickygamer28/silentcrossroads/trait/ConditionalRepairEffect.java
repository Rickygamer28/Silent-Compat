package io.github.rickygamer28.silentcrossroads.trait;

import io.github.rickygamer28.silentcrossroads.Config;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.traits.TraitActionContext;
import net.silentchaos512.gear.api.traits.TraitEffect;
import net.silentchaos512.gear.api.traits.TraitEffectType;

import java.util.Collection;
import java.util.List;

/** Repairs the gear every interval_ticks (faster with each level) while a condition holds: in lava, in sunlight... */
public class ConditionalRepairEffect extends TraitEffect {
    public static final MapCodec<ConditionalRepairEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("interval_ticks").forGetter(e -> e.interval),
            Codec.INT.optionalFieldOf("amount", 1).forGetter(e -> e.amount),
            Condition.CODEC.optionalFieldOf("condition", Condition.ALWAYS).forGetter(e -> e.condition)
    ).apply(i, ConditionalRepairEffect::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConditionalRepairEffect> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

    private final int interval;
    private final int amount;
    private final Condition condition;

    public ConditionalRepairEffect(int interval, int amount, Condition condition) {
        this.interval = Math.max(1, interval);
        this.amount = amount;
        this.condition = condition;
    }

    @Override
    public TraitEffectType<?> type() {
        return SilentCrossroadsTraits.CONDITIONAL_REPAIR.get();
    }

    @Override
    public void onUpdate(TraitActionContext context, boolean isEquipped) {
        Player player = context.player();
        ItemStack gear = context.gear();
        if (player == null || player.level().isClientSide || !gear.isDamaged() || Config.disabled(this)) return;
        int every = Math.max(1, (int) (interval / Math.max(1, context.traitLevel()) / Config.get(Config.REPAIR_SPEED)));
        if (player.tickCount % every != 0 || condition.strength(player) <= 0f) return;
        gear.setDamageValue(Math.max(0, gear.getDamageValue() - amount));
    }

    @Override
    public Collection<String> getExtraWikiLines() {
        return List.of("  - Repairs " + amount + " every " + interval / 20f + "s (" + condition.kind().getSerializedName() + ")");
    }
}
