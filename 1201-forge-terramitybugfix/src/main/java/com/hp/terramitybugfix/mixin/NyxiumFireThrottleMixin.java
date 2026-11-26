package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.potion.NyxiumFireMobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复冥火效果（NyxiumFireMobEffect）每 1 tick 触发伤害导致的 20Hz 受击事件风暴与去无敌帧整合包 60 DPS 秒杀问题：
 * 节流至每 10 tick（每秒 2 次）结算，与原版无敌帧实际 DPS 保持一致且彻底消除高频事件开销。
 */
@Mixin(NyxiumFireMobEffect.class)
public abstract class NyxiumFireThrottleMixin {
    @Inject(method = "isDurationEffectTick", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$throttleNyxiumFire(int duration, int amplifier, CallbackInfoReturnable<Boolean> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            cir.setReturnValue(duration % 10 == 0);
        }
    }
}
