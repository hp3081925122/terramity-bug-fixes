package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmEffectFixHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 标记 LivingEntity#onEffectUpdated 属性重挂窗口，供 MobEffectRenewalGuardMixin 区分活跃药水续期与真正到期。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityEffectRefreshMixin {
    @Inject(method = "onEffectUpdated", at = @At("HEAD"))
    private void terramitybugfix$enterEffectRenewal(MobEffectInstance effect, boolean forced, Entity source, CallbackInfo ci) {
        if (forced) {
            TmEffectFixHelper.enterEffectRenewal();
        }
    }

    @Inject(method = "onEffectUpdated", at = @At("RETURN"))
    private void terramitybugfix$exitEffectRenewal(MobEffectInstance effect, boolean forced, Entity source, CallbackInfo ci) {
        if (forced) {
            TmEffectFixHelper.exitEffectRenewal();
        }
    }
}
