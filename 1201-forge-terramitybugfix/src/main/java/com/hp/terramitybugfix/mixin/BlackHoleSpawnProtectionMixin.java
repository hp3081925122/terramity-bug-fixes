package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.procedures.BlackHoleOnInitialEntitySpawnProcedure;
import net.mcreator.terramity.procedures.MicroBlackHoleOnInitialEntitySpawnProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 保护黑洞与微黑洞初始生成清场过程：禁止摧毁基岩、传送门框架、命令方块与箱子等方块实体，且尊重 ALLOW_TERRAMITY_EXPLOSIVES 与 mobGriefing。
 */
@Mixin(value = {BlackHoleOnInitialEntitySpawnProcedure.class, MicroBlackHoleOnInitialEntitySpawnProcedure.class}, remap = false)
public abstract class BlackHoleSpawnProtectionMixin {
    @Redirect(
            method = "*",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z",
                    remap = true
            )
    )
    private static boolean terramitybugfix$protectIndestructibleBlocks(LevelAccessor world, BlockPos pos, BlockState newState, int flags) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)
                && world instanceof ServerLevel serverLevel) {
            if (!TmBugfixHelpers.canTerramityExplosiveBreakBlocks(serverLevel)) {
                return false;
            }
            if (!serverLevel.isLoaded(pos)) {
                return false;
            }
            BlockState current = serverLevel.getBlockState(pos);
            if (TmWave2Helper.isProtectedFromMassDestruction(serverLevel, pos, current)) {
                return false;
            }
        }
        return world.setBlock(pos, newState, flags);
    }
}
