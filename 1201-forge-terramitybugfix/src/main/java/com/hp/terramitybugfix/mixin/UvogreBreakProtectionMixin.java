package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.procedures.UvogreSlamProcedure;
import net.mcreator.terramity.procedures.UvogreSwingProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 保护食人魔（Uvogre）砸地与挥击破坏地形：
 * 严禁摧毁基岩、传送门、命令方块、容器与可选高抗爆方块（黑曜石），同时尊重原版 mobGriefing 游戏规则。
 */
@Mixin(value = {UvogreSlamProcedure.class, UvogreSwingProcedure.class}, remap = false)
public abstract class UvogreBreakProtectionMixin {
    @Redirect(
            method = "*",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/Block;dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)V",
                    remap = true
            )
    )
    private static void terramitybugfix$guardDropResources(BlockState state, LevelAccessor world, BlockPos pos, BlockEntity be) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance) && world instanceof ServerLevel serverLevel) {
            boolean protectHighRes = TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.waveEffectsProtectHighResistanceBlocks);
            if (!serverLevel.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                    || !serverLevel.isLoaded(pos)
                    || !TmBugfixHelpers.canShockwaveBreakBlock(serverLevel, pos, state, protectHighRes)) {
                return;
            }
        }
        Block.dropResources(state, world, pos, be);
    }

    @Redirect(
            method = "*",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;destroyBlock(Lnet/minecraft/core/BlockPos;Z)Z",
                    remap = true
            )
    )
    private static boolean terramitybugfix$guardDestroyBlock(LevelAccessor world, BlockPos pos, boolean dropBlock) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance) && world instanceof ServerLevel serverLevel) {
            boolean protectHighRes = TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.waveEffectsProtectHighResistanceBlocks);
            if (!serverLevel.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                    || !serverLevel.isLoaded(pos)
                    || !TmBugfixHelpers.canShockwaveBreakBlock(serverLevel, pos, serverLevel.getBlockState(pos), protectHighRes)) {
                return false;
            }
        }
        return world.destroyBlock(pos, dropBlock);
    }
}
