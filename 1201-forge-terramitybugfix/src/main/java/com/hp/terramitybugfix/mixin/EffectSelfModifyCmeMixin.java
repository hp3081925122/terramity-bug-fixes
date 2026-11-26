package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import net.mcreator.terramity.procedures.FlippedGravityOnEffectActiveTickProcedure;
import net.mcreator.terramity.procedures.SlamStateActiveTickConditionProcedure;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 FlippedGravity 与 SlamState 在 applyEffectTick 中直接修改 activeEffects 导致 CME 截断其余药水的问题。
 */
@Mixin(value = {
        FlippedGravityOnEffectActiveTickProcedure.class,
        SlamStateActiveTickConditionProcedure.class
}, remap = false)
public abstract class EffectSelfModifyCmeMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;removeEffect(Lnet/minecraft/world/effect/MobEffect;)Z",
                    remap = true
            ),
            require = 0
    )
    private static boolean terramitybugfix$deferRemove(LivingEntity entity, MobEffect effect) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return entity.removeEffect(effect);
        }
        TmEffectFixHelper.deferRemoveEffect(entity, effect);
        return true;
    }

    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z",
                    remap = true
            ),
            require = 0
    )
    private static boolean terramitybugfix$deferAdd(LivingEntity entity, MobEffectInstance instance) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return entity.addEffect(instance);
        }
        TmEffectFixHelper.deferAddEffect(entity, instance);
        return true;
    }
}
