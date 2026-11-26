package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.BombFlowerEmptyBoneMealSuccessConditionProcedure;
import net.minecraftforge.event.entity.player.BonemealEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 取消 BombFlowerEmptyBoneMealSuccessConditionProcedure 上误挂载的全局无用 BonemealEvent 监听器。
 */
@Mixin(value = BombFlowerEmptyBoneMealSuccessConditionProcedure.class, remap = false)
public abstract class BombFlowerBonemealEventFixMixin {
    @Inject(method = "onBonemeal", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$skipUselessGlobalBonemealHook(BonemealEvent event, CallbackInfo ci) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            ci.cancel();
        }
    }
}
