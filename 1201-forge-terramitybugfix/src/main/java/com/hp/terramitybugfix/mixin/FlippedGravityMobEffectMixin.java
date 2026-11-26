package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import net.mcreator.terramity.potion.FlippedGravityMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复反转重力（FlippedGravityMobEffect）：
 * 使用固定 UUID 瞬态 MULTIPLY_TOTAL(-2.0) 修饰符替代直接改写持久化 ENTITY_GRAVITY BaseValue，
 * 彻底消除重登/死亡/刷新不配对导致的永久倒飞坏档与非标准生物 NPE。
 */
@Mixin(FlippedGravityMobEffect.class)
public abstract class FlippedGravityMobEffectMixin extends MobEffect {
    protected FlippedGravityMobEffectMixin(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Inject(method = "addAttributeModifiers", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$safeAddFlippedGravity(LivingEntity entity, AttributeMap attributeMap, int amplifier, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        super.addAttributeModifiers(entity, attributeMap, amplifier);
        TmEffectFixHelper.applyTransientModifierSafe(
                entity,
                ForgeMod.ENTITY_GRAVITY.get(),
                TmEffectFixHelper.FLIPPED_GRAVITY_UUID,
                "terramitybugfix:flipped_gravity",
                -2.0,
                AttributeModifier.Operation.MULTIPLY_TOTAL
        );
    }

    @Inject(method = "removeAttributeModifiers", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$safeRemoveFlippedGravity(LivingEntity entity, AttributeMap attributeMap, int amplifier, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        super.removeAttributeModifiers(entity, attributeMap, amplifier);
        TmEffectFixHelper.removeModifierSafe(entity, ForgeMod.ENTITY_GRAVITY.get(), TmEffectFixHelper.FLIPPED_GRAVITY_UUID);
    }
}
