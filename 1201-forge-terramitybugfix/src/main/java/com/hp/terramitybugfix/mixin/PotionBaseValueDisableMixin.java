package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.EntityAttackingEffectExpiresProcedure;
import net.mcreator.terramity.procedures.EntityAttackingEffectStartedappliedProcedure;
import net.mcreator.terramity.procedures.FlippedGravityEffectStartedappliedProcedure;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 禁用直接改写持久化属性 BaseValue 的 3 个药水过程（已由瞬态修饰符接管），防止外部直接调用破坏属性。
 */
@Mixin(value = {
        FlippedGravityEffectStartedappliedProcedure.class,
        EntityAttackingEffectStartedappliedProcedure.class,
        EntityAttackingEffectExpiresProcedure.class
}, remap = false)
public abstract class PotionBaseValueDisableMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$cancelDirectBaseValueMutation(Entity entity, CallbackInfo ci) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            ci.cancel();
        }
    }
}
