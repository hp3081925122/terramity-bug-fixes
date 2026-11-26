package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.block.DaemoniumGlassBlock;
import net.mcreator.terramity.block.PermeableOneWayStoneBlock;
import net.mcreator.terramity.block.VoidGlassBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复虚空玻璃、恶魔玻璃与单向透视石 getLightBlock 返回 15 导致玻璃完全不透光的异常。
 */
@Mixin({VoidGlassBlock.class, DaemoniumGlassBlock.class, PermeableOneWayStoneBlock.class})
public abstract class GlassLightFixMixin {
    @Inject(method = "getLightBlock", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$allowLightThroughGlass(BlockState state, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            cir.setReturnValue(0);
        }
    }
}
