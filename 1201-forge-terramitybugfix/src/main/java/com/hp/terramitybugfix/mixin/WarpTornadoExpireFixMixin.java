package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.procedures.WarpTornadoBlockAddedProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复跃迁龙卷（WarpTornadoBlockAddedProcedure）400 tick 到期清理时无条件覆写为空气的问题：
 * 清理前校验区块已加载且当前位置仍是 WARP_TORNADO，避免摧毁玩家后续放置的方块。
 */
@Mixin(value = WarpTornadoBlockAddedProcedure.class, remap = false)
public abstract class WarpTornadoExpireFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeExpireCleanup(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        BlockState state = serverLevel.getBlockState(pos);
        if (state.getBlock().getStateDefinition().getProperty("animation") instanceof IntegerProperty intProp && intProp.getPossibleValues().contains(0)) {
            serverLevel.setBlock(pos, state.setValue(intProp, 0), 3);
        }
        TerramityMod.queueServerWork(400, () -> {
            if (serverLevel.isLoaded(pos) && serverLevel.getBlockState(pos).is(TerramityModBlocks.WARP_TORNADO.get())) {
                serverLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                serverLevel.sendParticles(ParticleTypes.CLOUD, x, y, z, 20, 0.0, 0.0, 0.0, 0.2);
            }
        });
    }
}
