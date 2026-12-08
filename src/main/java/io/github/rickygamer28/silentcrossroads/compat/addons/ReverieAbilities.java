package io.github.rickygamer28.silentcrossroads.compat.addons;

import io.github.rickygamer28.silentcrossroads.Config;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Two ReverieGear weapons that don't do what they promise on their own:
 * <ul>
 *     <li>The Lunge Spear can be held like a trident but does nothing on release. Here, charging it and letting go
 *     dashes you forward and strikes everything along the thrust.</li>
 *     <li>The Gale Spinner's whirl hits for a quarter of the weapon's damage, and most pulses land inside the
 *     targets' hurt cooldown. Here, whirl hits are stronger and each one clears that cooldown so the next lands.</li>
 * </ul>
 * Reverie Gear Fixes reworks the same two weapons, so nothing here runs when it is installed.
 */
public final class ReverieAbilities {
    private static final ResourceLocation LUNGE_SPEAR = ResourceLocation.fromNamespaceAndPath("reveriegear", "lunge_spear");
    private static final ResourceLocation GALE_SPINNER = ResourceLocation.fromNamespaceAndPath("reveriegear", "gale_spinner");
    private static final int CHARGE_TICKS = 12;       // a little over half a second before release does anything
    private static final int FULL_CHARGE_TICKS = 30;
    private static final int COOLDOWN_TICKS = 40;

    private ReverieAbilities() {}

    public static boolean active() {
        return !ModList.get().isLoaded("reverie_gear_fixes");
    }

    private static boolean is(ItemStack stack, ResourceLocation id) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id);
    }

    // ------------------------------------------------------------------ Lunge Spear

    @SubscribeEvent
    public static void onReleaseUse(LivingEntityUseItemEvent.Stop event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !is(event.getItem(), LUNGE_SPEAR)) return;
        if (!Config.get(Config.LUNGE_SPEAR)) return;
        ItemStack spear = event.getItem();
        int charged = spear.getUseDuration(player) - event.getDuration();
        if (charged < CHARGE_TICKS || player.getCooldowns().isOnCooldown(spear.getItem())) return;
        float strength = Math.min(1f, (float) charged / FULL_CHARGE_TICKS);

        Vec3 look = player.getLookAngle();
        Vec3 dir = new Vec3(look.x, look.y * 0.25, look.z).normalize();
        double reach = player.entityInteractionRange() * (1.5 + strength);

        // the dash
        player.setDeltaMovement(dir.scale(0.9 + 0.9 * strength).add(0, 0.1, 0));
        player.hurtMarked = true;

        // everything along the thrust, out to the reach
        float damage = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * (1 + 0.5 * strength)
                * Config.get(Config.LUNGE_DAMAGE));
        Vec3 start = player.position().add(0, player.getBbHeight() * 0.5, 0);
        AABB box = player.getBoundingBox().expandTowards(dir.scale(reach)).inflate(1.0);
        int hits = 0;
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !player.isAlliedTo(e) && !e.isSpectator())) {
            Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(start);
            double along = to.dot(dir);
            if (along < 0 || along > reach) continue;
            if (to.subtract(dir.scale(along)).length() > 0.9 + target.getBbWidth() * 0.5) continue;
            if (target.hurt(player.damageSources().playerAttack(player), damage)) {
                target.knockback(0.5 + 0.5 * strength, -dir.x, -dir.z);
                hits++;
            }
        }

        InteractionHand hand = player.getMainHandItem() == spear ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        spear.hurtAndBreak(1 + hits, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        player.getCooldowns().addCooldown(spear.getItem(), COOLDOWN_TICKS);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.PLAYERS, 1.0f, 0.8f + 0.3f * strength);
        player.causeFoodExhaustion(0.3f);
    }

    // ------------------------------------------------------------------ Gale Spinner

    private static boolean whirling(Player player) {
        return player.isUsingItem() && is(player.getUseItem(), GALE_SPINNER);
    }

    @SubscribeEvent
    public static void onWhirlHit(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof Player player && event.getSource().getDirectEntity() == player
                && whirling(player)) {
            event.setAmount(event.getAmount() * (float) Config.get(Config.GALE_SPINNER_DAMAGE));
        }
    }

    @SubscribeEvent
    public static void onWhirlDamaged(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof Player player && event.getSource().getDirectEntity() == player
                && whirling(player)) {
            event.getEntity().invulnerableTime = 0;   // the next pulse lands instead of being eaten by the cooldown
        }
    }

    // ------------------------------------------------------------------ tooltips

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (is(event.getItemStack(), LUNGE_SPEAR) && Config.get(Config.LUNGE_SPEAR)) {
            event.getToolTip().add(Component.translatable("tooltip.silentcrossroads.lunge_spear").withStyle(ChatFormatting.GOLD));
        }
    }
}
