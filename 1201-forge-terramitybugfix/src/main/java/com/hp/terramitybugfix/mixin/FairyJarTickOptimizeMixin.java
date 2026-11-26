package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.BlueFairyJarOnTickUpdateProcedure;
import net.mcreator.terramity.procedures.GreenFairyJarOnTickUpdateProcedure;
import net.mcreator.terramity.procedures.PinkFairyJarOnTickUpdateProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 消除蓝/绿/粉仙灵罐（Fairy Jar）每 tick 2~3 次无意义 sendBlockUpdated 网络发包风暴：
 * 仙灵罐的 timer 和 particle 仅在服务端持久数据内部计数，客户端并不渲染该 NBT，无需每刻广播整方块数据包。
 */
@Mixin(value = {
        BlueFairyJarOnTickUpdateProcedure.class,
        GreenFairyJarOnTickUpdateProcedure.class,
        PinkFairyJarOnTickUpdateProcedure.class
}, remap = false)
public abstract class FairyJarTickOptimizeMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;sendBlockUpdated(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;I)V",
                    remap = true
            )
    )
    private static void terramitybugfix$skipRedundantFairyJarSync(Level level, BlockPos pos, BlockState oldState, BlockState newState, int flags) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeHighFreqBlockTicks)) {
            level.sendBlockUpdated(pos, oldState, newState, flags);
        }
    }
}
