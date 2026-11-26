package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import net.mcreator.terramity.potion.DivineFlightMobEffect;
import net.mcreator.terramity.potion.HexedMobEffect;
import net.mcreator.terramity.potion.PhasingMobEffect;
import net.mcreator.terramity.potion.UniversalTranscendenceMobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截 4 种带副作用到期过程的药水效果在活跃续期（LivingEntity#onEffectUpdated）时通过 removeAttributeModifiers 误触发到期逻辑：
 * 防止诅咒（Hexed）刷新时长时当场腰斩玩家血量，以及神圣飞行、相位、超凡入圣续期时提前解除效果。
 */
@Mixin(value = {
        HexedMobEffect.class,
        DivineFlightMobEffect.class,
        PhasingMobEffect.class,
        UniversalTranscendenceMobEffect.class
})
public abstract class MobEffectRenewalGuardMixin {
    @Inject(method = "removeAttributeModifiers", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$skipExpiryOnRefresh(LivingEntity entity, AttributeMap attributeMap, int amplifier, CallbackInfo ci) {
        if (TmEffectFixHelper.isInEffectRenewal()
                && TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            ci.cancel();
        }
    }
}
