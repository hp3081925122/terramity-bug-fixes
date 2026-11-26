package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.procedures.PlaceCardboardBlockProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复便携纸板堡垒方块放置（PlaceCardboardBlockProcedure）：
 * 1. 仅允许替换真正空气（isAir），禁止覆盖末地/下界传送门、流体、红石与非完整方块；
 * 2. 登记为临时方块，挖掘时不产出掉落物且 600 tick 到期仅清理自身临时方块，绝不误删玩家自建纸板箱。
 */
@Mixin(value = PlaceCardboardBlockProcedure.class, remap = false)
public abstract class PlaceCardboardBlockFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safePlaceTempCardboard(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!serverLevel.isLoaded(pos) || !serverLevel.getBlockState(pos).isAir()) {
            return;
        }

        Block chosen;
        if (serverLevel.random.nextDouble() < 0.1) {
            chosen = TerramityModBlocks.CARDBOARD_BOX_MARKED.get();
        } else if (serverLevel.random.nextDouble() < 0.1) {
            chosen = TerramityModBlocks.CARDBOARD_BOX.get();
        } else {
            chosen = TerramityModBlocks.CARDBOARD_BLOCK.get();
        }

        serverLevel.setBlock(pos, chosen.defaultBlockState(), 3);
        TmWave2Helper.markTemporaryBlock(serverLevel, pos, 600, Blocks.AIR.defaultBlockState());

        final Block expectedBlock = chosen;
        TerramityMod.queueServerWork(600, () -> {
            if (serverLevel.isLoaded(pos)
                    && TmWave2Helper.isTemporaryBlock(serverLevel, pos)
                    && serverLevel.getBlockState(pos).is(expectedBlock)) {
                serverLevel.setBlock(pos, TmWave2Helper.consumeRestoreState(serverLevel, pos), 3);
            }
        });
    }
}
