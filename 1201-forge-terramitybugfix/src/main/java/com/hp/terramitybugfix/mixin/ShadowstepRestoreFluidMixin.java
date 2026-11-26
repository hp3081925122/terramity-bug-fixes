package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.procedures.ShadowstepBlockOnTickUpdateProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 暗影步方块到期清理时若原位原本覆盖了水/岩浆源，还原原流体状态而非覆写空气。
 */
@Mixin(value = ShadowstepBlockOnTickUpdateProcedure.class, remap = false)
public abstract class ShadowstepRestoreFluidMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z",
                    remap = true
            )
    )
    private static boolean terramitybugfix$restoreOriginalFluidOnExpire(LevelAccessor world, BlockPos pos, BlockState airState, int flags) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)
                && world instanceof ServerLevel serverLevel) {
            return serverLevel.setBlock(pos, TmWave2Helper.consumeRestoreState(serverLevel, pos), flags);
        }
        return world.setBlock(pos, airState, flags);
    }
}
