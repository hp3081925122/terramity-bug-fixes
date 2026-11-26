package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.SpikesUpdateTickProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 优化尖刺方块（SpikesUpdateTickProcedure）：状态未发生变化时跳过 setBlock，避免每 3 tick 重复触发邻块更新与区块重绘。
 */
@Mixin(value = SpikesUpdateTickProcedure.class, remap = false)
public abstract class SpikesTickOptimizeMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z",
                    remap = true
            )
    )
    private static boolean terramitybugfix$skipNoOpSpikeSetBlock(LevelAccessor world, BlockPos pos, BlockState newState, int flags) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeHighFreqBlockTicks)) {
            if (world.getBlockState(pos).equals(newState)) {
                return false;
            }
        }
        return world.setBlock(pos, newState, flags);
    }
}
