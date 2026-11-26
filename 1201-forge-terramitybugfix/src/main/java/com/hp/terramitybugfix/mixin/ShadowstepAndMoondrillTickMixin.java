package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.MoondrillCannonUpdateTickProcedure;
import net.mcreator.terramity.procedures.ShadowstepBlockOnTickUpdateProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 消除暗影步方块（ShadowstepBlock）与月钻加农炮（MoondrillCannon）每刻计数更新时 20Hz 的无意义 sendBlockUpdated 网络包。
 */
@Mixin(value = {
        ShadowstepBlockOnTickUpdateProcedure.class,
        MoondrillCannonUpdateTickProcedure.class
}, remap = false)
public abstract class ShadowstepAndMoondrillTickMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;sendBlockUpdated(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;I)V",
                    remap = true
            )
    )
    private static void terramitybugfix$skipTimerSyncPacket(Level level, BlockPos pos, BlockState oldState, BlockState newState, int flags) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeHighFreqBlockTicks)) {
            level.sendBlockUpdated(pos, oldState, newState, flags);
        }
    }
}
