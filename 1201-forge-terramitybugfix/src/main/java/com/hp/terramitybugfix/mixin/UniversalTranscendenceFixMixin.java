package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import net.mcreator.terramity.potion.UniversalTranscendenceMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复超凡入圣（UniversalTranscendenceMobEffect）冒险/旁观/续期刷新永久提权创造模式漏洞，
 * 并保护非玩家实体的原始 noGravity 状态。
 */
@Mixin(UniversalTranscendenceMobEffect.class)
public abstract class UniversalTranscendenceFixMixin extends MobEffect {
    protected UniversalTranscendenceFixMixin(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Inject(method = "addAttributeModifiers", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$safeStartUniversalTranscendence(LivingEntity entity, AttributeMap attributeMap, int amplifier, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        super.addAttributeModifiers(entity, attributeMap, amplifier);
        TmEffectFixHelper.startUniversalTranscendence(entity);
    }

    @Inject(method = "removeAttributeModifiers", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$safeEndUniversalTranscendence(LivingEntity entity, AttributeMap attributeMap, int amplifier, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        super.removeAttributeModifiers(entity, attributeMap, amplifier);
        TmEffectFixHelper.endUniversalTranscendence(entity);
    }
}
