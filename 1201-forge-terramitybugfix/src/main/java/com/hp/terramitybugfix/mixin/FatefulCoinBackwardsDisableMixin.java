package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.FatefulCoinBackwardsProcedure;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 禁用重复注册的 FatefulCoinBackwardsProcedure 受击监听：
 * FatefulCoinProcProcedure 已同时处理攻击方与受击方 50% 概率 1.5 倍伤害，原双监听会导致佩戴者受击时连续掷两次硬币（最高承受 2.25 倍伤害）。
 */
@Mixin(value = FatefulCoinBackwardsProcedure.class, remap = false)
public abstract class FatefulCoinBackwardsDisableMixin {
    @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$disableDuplicateDefendRoll(LivingHurtEvent event, CallbackInfo ci) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            ci.cancel();
        }
    }
}
