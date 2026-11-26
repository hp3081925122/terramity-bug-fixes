package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.block.StygianBloodBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 消除冥河之血（StygianBloodBlock）每格每刻（20Hz）无限自排程的方块计划刻风暴，同时完整保留 LiquidBlock 自身流体流动机制。
 */
@Mixin(StygianBloodBlock.class)
public abstract class StygianBloodBlockMixin {
    @Redirect(
            method = "onPlace",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void terramitybugfix$skipInitialBlockTick(Level level, BlockPos pos, Block block, int delay) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeHighFreqBlockTicks)) {
            level.scheduleTick(pos, block, delay);
        }
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void terramitybugfix$skipRepeatBlockTick(ServerLevel level, BlockPos pos, Block block, int delay) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeHighFreqBlockTicks)) {
            level.scheduleTick(pos, block, delay);
        }
    }
}
