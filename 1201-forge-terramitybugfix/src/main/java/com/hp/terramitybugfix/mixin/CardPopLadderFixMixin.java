package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.procedures.CardPopLadderProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复便携纸板堡垒临时梯子（CardPopLadderProcedure）：仅替换空气并登记为临时方块防刷梯子与防误删玩家自建梯子。
 */
@Mixin(value = CardPopLadderProcedure.class, remap = false)
public abstract class CardPopLadderFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeTempLadders(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        for (int dy = -3; dy <= 0; dy++) {
            BlockPos pos = BlockPos.containing(x, y + dy, z + 1.0);
            if (!serverLevel.isLoaded(pos) || !serverLevel.getBlockState(pos).isAir()) {
                continue;
            }
            serverLevel.setBlock(pos, Blocks.LADDER.defaultBlockState(), 3);
            TmWave2Helper.markTemporaryBlock(serverLevel, pos, 600, Blocks.AIR.defaultBlockState());
            TerramityMod.queueServerWork(600, () -> {
                if (serverLevel.isLoaded(pos)
                        && TmWave2Helper.isTemporaryBlock(serverLevel, pos)
                        && serverLevel.getBlockState(pos).is(Blocks.LADDER)) {
                    serverLevel.setBlock(pos, TmWave2Helper.consumeRestoreState(serverLevel, pos), 3);
                }
            });
        }
    }
}
