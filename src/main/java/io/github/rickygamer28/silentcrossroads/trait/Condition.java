package io.github.rickygamer28.silentcrossroads.trait;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.Locale;
import java.util.Optional;

/**
 * A check on the player holding or wearing the gear. Used by the conditional trait effects.
 * {@link #strength(Player)} is 0 when the condition fails and 1 when it holds fully; moon-based kinds scale between.
 */
public record Condition(Kind kind, Optional<TagKey<Block>> blockTag) {
    public static final Condition ALWAYS = new Condition(Kind.ALWAYS, Optional.empty());

    public static final Codec<Condition> CODEC = RecordCodecBuilder.create(i -> i.group(
            Kind.CODEC.fieldOf("kind").forGetter(Condition::kind),
            TagKey.codec(Registries.BLOCK).optionalFieldOf("block_tag").forGetter(Condition::blockTag)
    ).apply(i, Condition::new));

    public float strength(Player player) {
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        return switch (kind) {
            case ALWAYS -> 1f;
            case NIGHT -> on(!level.isDay());
            case DAY -> on(level.isDay());
            case RAINING -> on(level.isRainingAt(pos.above()));
            case STORMING -> on(level.isThundering() && level.canSeeSky(pos.above()));
            case IN_WATER -> on(player.isInWater());
            case IN_LAVA -> on(player.isInLava());
            case SUNLIGHT -> on(level.isDay() && !level.isRaining() && level.canSeeSky(pos.above()));
            case OPEN_SKY -> on(level.canSeeSky(pos.above()));
            case OPEN_SKY_NIGHT -> on(!level.isDay() && level.canSeeSky(pos.above()));
            case DARK -> on(level.getMaxLocalRawBrightness(pos) < 7);
            case SNEAKING -> on(player.isShiftKeyDown());
            case SPRINTING -> on(player.isSprinting());
            case FALLING -> on(!player.onGround() && player.fallDistance > 2f);
            case LOW_HEALTH -> on(player.getHealth() < player.getMaxHealth() / 2f);
            case MOONLIGHT -> level.isDay() ? 0f : level.getMoonBrightness();
            case FULL_MOON -> on(!level.isDay() && level.getMoonPhase() == 0);
            case IN_NETHER -> on(level.dimension() == Level.NETHER);
            case IN_END -> on(level.dimension() == Level.END);
            case ON_BLOCK -> on(blockTag.isPresent() && level.getBlockState(pos.below()).is(blockTag.get()));
            case NEAR_BLOCK -> on(blockTag.isPresent() && isNear(level, pos, blockTag.get()));
        };
    }

    private static float on(boolean value) {
        return value ? 1f : 0f;
    }

    private static boolean isNear(Level level, BlockPos center, TagKey<Block> tag) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 2, 2))) {
            if (level.getBlockState(p).is(tag)) return true;
        }
        return false;
    }

    public enum Kind implements StringRepresentable {
        ALWAYS, NIGHT, DAY, RAINING, STORMING, IN_WATER, IN_LAVA, SUNLIGHT, OPEN_SKY, OPEN_SKY_NIGHT, DARK,
        SNEAKING, SPRINTING, FALLING, LOW_HEALTH, MOONLIGHT, FULL_MOON, IN_NETHER, IN_END, ON_BLOCK, NEAR_BLOCK;

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
