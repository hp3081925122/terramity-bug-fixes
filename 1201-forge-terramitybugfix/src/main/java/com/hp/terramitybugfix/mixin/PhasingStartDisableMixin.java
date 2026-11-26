package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.PhasingEffectStartedappliedProcedure;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 禁止相位效果启动时直接调用 Entity#setInvulnerable(true)，改由 TmBugfixEvents 的 LivingAttackEvent 接管无敌判定。
 */
@Mixin(value = PhasingEffectStartedappliedProcedure.class, remap = false)
public abstract class PhasingStartDisableMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$skipSetInvulnerableTrue(Entity entity, CallbackInfo ci) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            ci.cancel();
        }
    }
}
