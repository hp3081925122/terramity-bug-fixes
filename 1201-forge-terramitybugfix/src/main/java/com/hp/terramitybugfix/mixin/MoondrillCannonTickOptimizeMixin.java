package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.block.MoondrillCannonBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化月钻加农炮（MoondrillCannonBlock）计划刻：
 * 空闲状态（BLOCKSTATE != 2）不再每 tick 永久自排程，仅在发射进入冷却态（BLOCKSTATE == 2）时排程倒计时，冷却结束即停止。
 */
@Mixin(MoondrillCannonBlock.class)
public abstract class MoondrillCannonTickOptimizeMixin {
    @Redirect(
            method = "onPlace",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void terramitybugfix$onlyScheduleOnPlaceIfCooling(Level level, BlockPos pos, Block block, int delay, BlockState blockstate) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeHighFreqBlockTicks)
                || blockstate.getValue(MoondrillCannonBlock.BLOCKSTATE) == 2) {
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
    private void terramitybugfix$onlyRescheduleIfStillCooling(ServerLevel level, BlockPos pos, Block block, int delay) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeHighFreqBlockTicks)) {
            level.scheduleTick(pos, block, delay);
            return;
        }
        BlockState current = level.getBlockState(pos);
        if (current.getBlock() == block && current.getValue(MoondrillCannonBlock.BLOCKSTATE) == 2) {
            level.scheduleTick(pos, block, delay);
        }
    }

    @Inject(method = "neighborChanged", at = @At("TAIL"))
    private void terramitybugfix$kickTickWhenEnteredCooldown(BlockState blockstate, Level world, BlockPos pos, Block neighborBlock, BlockPos fromPos, boolean moving, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeHighFreqBlockTicks) || world.isClientSide()) {
            return;
        }
        BlockState current = world.getBlockState(pos);
        if (current.getBlock() == (Object) this && current.getValue(MoondrillCannonBlock.BLOCKSTATE) == 2) {
            world.scheduleTick(pos, (Block) (Object) this, 1);
        }
    }
}
