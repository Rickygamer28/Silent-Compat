package io.github.rickygamer28.silentcrossroads.compat.addons;

import io.github.rickygamer28.silentcrossroads.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.silentchaos512.gear.util.IAoeTool;

import java.util.List;

/**
 * Area tools from Silent Gear add-ons (ReverieGear's Mode Pickaxe and Wide Excavator) break a whole tunnel or plane
 * per swing at the speed of one block. This makes each swing take a share of the time the extra blocks would take
 * on their own (Config.AOE_TIME_FACTOR), so they stay much faster than mining block by block without being instant.
 * Silent Gear's own hammers and excavators are left as they are. Sneaking mines a single block at full speed.
 */
public final class AreaToolBalance {
    private static final String FIX_MOD = "reverie_gear_fixes";   // balances the same tools; it wins when present
    private static final ThreadLocal<Boolean> MEASURING = ThreadLocal.withInitial(() -> false);

    private AreaToolBalance() {}

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (MEASURING.get()) return;
        Player player = event.getEntity();
        ItemStack tool = player.getMainHandItem();
        if (!(tool.getItem() instanceof IAoeTool aoe) || player.isShiftKeyDown()) return;
        String ns = BuiltInRegistries.ITEM.getKey(tool.getItem()).getNamespace();
        if (!ns.equals("reveriegear") || ModList.get().isLoaded(FIX_MOD)) return;
        double factor = Config.get(Config.AOE_TIME_FACTOR);
        if (factor <= 0) return;
        BlockPos origin = event.getPosition().orElse(null);
        if (origin == null) return;

        Level level = player.level();
        HitResult hit = aoe.rayTraceBlocks(level, player);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK
                || !blockHit.getBlockPos().equals(origin)) return;
        List<BlockPos> extra;
        try {
            extra = aoe.getExtraBlocks(level, blockHit, player, tool);
        } catch (RuntimeException e) {
            return;
        }
        if (extra.isEmpty()) return;

        // time = hardness / speed, so the cost of each block is its hardness over the speed the tool mines it at
        float speed = event.getNewSpeed();
        double firstTime = time(event.getState(), level, origin, speed);
        if (firstTime <= 0) return;
        double extraTime = 0;
        MEASURING.set(true);
        try {
            for (BlockPos pos : extra) {
                if (pos.equals(origin)) continue;
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) continue;
                extraTime += time(state, level, pos, player.getDigSpeed(state, pos));
            }
        } finally {
            MEASURING.set(false);
        }
        double total = firstTime + extraTime * factor;
        event.setNewSpeed((float) (speed * firstTime / total));   // never faster than the first block alone
    }

    private static double time(BlockState state, Level level, BlockPos pos, float speed) {
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0 || speed <= 0) return 0;
        return hardness / speed;
    }
}
