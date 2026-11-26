package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.block.ShadowstepBlockBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 为暗影步方块（ShadowstepBlock）补齐两项防泄漏保障：
 * 1. 当方块已被移除（不再是自身）时不再重复排程下一 tick；
 * 2. 启用随机刻兜底清理，防止区块意外卸载导致计划刻丢失后永久残留在世界中形成隐形阻挡方块，同时还原原本被覆盖的流体。
 */
@Mixin(ShadowstepBlockBlock.class)
public abstract class ShadowstepBlockMixin extends Block {
    protected ShadowstepBlockMixin(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeHighFreqBlockTicks) || super.isRandomlyTicking(state);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeHighFreqBlockTicks)) {
            // 若因区块卸载丢失了计划刻，随机刻触发时立即自动清理残留隐形方块并还原原流体
            if (!level.getBlockTicks().hasScheduledTick(pos, this)) {
                level.setBlock(pos, TmWave2Helper.consumeRestoreState(level, pos), 3);
            }
        }
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void terramitybugfix$skipRescheduleAfterRemoval(ServerLevel world, BlockPos pos, Block block, int delay) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeHighFreqBlockTicks)
                && !world.getBlockState(pos).is(this)) {
            return;
        }
        world.scheduleTick(pos, block, delay);
    }
}
