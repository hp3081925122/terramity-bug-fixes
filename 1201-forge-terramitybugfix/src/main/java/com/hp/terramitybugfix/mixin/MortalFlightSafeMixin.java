package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import net.mcreator.terramity.potion.MortalFlightMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.caelus.api.CaelusApi;

/**
 * 修复凡人飞行（MortalFlightMobEffect）：
 * Caelus 飞行属性仅注册在 Player 上，非玩家实体调用 getAttribute 返回 null 会立即 NPE 崩服。
 * 修复后安全判空、补全 super 调用并按固定 UUID 增删修饰符。
 */
@Mixin(MortalFlightMobEffect.class)
public abstract class MortalFlightSafeMixin extends MobEffect {
    protected MortalFlightSafeMixin(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Inject(method = "addAttributeModifiers", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$safeAddMortalFlight(LivingEntity entity, AttributeMap attributeMap, int amplifier, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        super.addAttributeModifiers(entity, attributeMap, amplifier);
        TmEffectFixHelper.applyTransientModifierSafe(
                entity,
                CaelusApi.getInstance().getFlightAttribute(),
                TmEffectFixHelper.MORTAL_FLIGHT_UUID,
                "mortal_flight",
                1.0,
                AttributeModifier.Operation.ADDITION
        );
    }

    @Inject(method = "removeAttributeModifiers", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$safeRemoveMortalFlight(LivingEntity entity, AttributeMap attributeMap, int amplifier, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        super.removeAttributeModifiers(entity, attributeMap, amplifier);
        TmEffectFixHelper.removeModifierSafe(
                entity,
                CaelusApi.getInstance().getFlightAttribute(),
                TmEffectFixHelper.MORTAL_FLIGHT_UUID
        );
    }
}
