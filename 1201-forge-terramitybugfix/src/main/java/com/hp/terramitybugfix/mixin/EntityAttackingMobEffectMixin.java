package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import net.mcreator.terramity.potion.EntityAttackingMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复实体攻击定身（EntityAttackingMobEffect）：
 * 使用固定 UUID 瞬态 MULTIPLY_TOTAL(-1.0) 修饰符替代直接对 MOVEMENT_SPEED BaseValue 增减 30.0，
 * 根治存盘重登后生物永久定身、获得 30 倍光速移动或无移速属性生物 NPE 崩服。
 */
@Mixin(EntityAttackingMobEffect.class)
public abstract class EntityAttackingMobEffectMixin extends MobEffect {
    protected EntityAttackingMobEffectMixin(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Inject(method = "addAttributeModifiers", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$safeAddEntityAttacking(LivingEntity entity, AttributeMap attributeMap, int amplifier, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        super.addAttributeModifiers(entity, attributeMap, amplifier);
        TmEffectFixHelper.applyTransientModifierSafe(
                entity,
                Attributes.MOVEMENT_SPEED,
                TmEffectFixHelper.ENTITY_ATTACKING_UUID,
                "terramitybugfix:entity_attacking",
                -1.0,
                AttributeModifier.Operation.MULTIPLY_TOTAL
        );
    }

    @Inject(method = "removeAttributeModifiers", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$safeRemoveEntityAttacking(LivingEntity entity, AttributeMap attributeMap, int amplifier, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        super.removeAttributeModifiers(entity, attributeMap, amplifier);
        TmEffectFixHelper.removeModifierSafe(entity, Attributes.MOVEMENT_SPEED, TmEffectFixHelper.ENTITY_ATTACKING_UUID);
    }
}
