package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.ImmunityOnEffectActiveTickProcedure;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复免疫效果（ImmunityOnEffectActiveTickProcedure）：
 * 不再在 LivingEntity#tickEffects 迭代过程中直接连续 9 次 removeEffect 触发 CME 截断其他药水，
 * 改为仅将确实存在的负面效果排入当前 tick 末尾延迟清除队列（新施加的已由 MobEffectEvent.Applicable 源头拦截）。
 */
@Mixin(value = ImmunityOnEffectActiveTickProcedure.class, remap = false)
public abstract class ImmunityCmeFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$deferImmunityClear(Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity lv) || lv.level().isClientSide()) {
            return;
        }
        checkAndDefer(lv, MobEffects.HUNGER);
        checkAndDefer(lv, MobEffects.WEAKNESS);
        checkAndDefer(lv, MobEffects.WITHER);
        checkAndDefer(lv, MobEffects.POISON);
        checkAndDefer(lv, MobEffects.MOVEMENT_SLOWDOWN);
        checkAndDefer(lv, MobEffects.DARKNESS);
        checkAndDefer(lv, MobEffects.BLINDNESS);
        checkAndDefer(lv, TerramityModMobEffects.NYXIUM_FIRE.get());
        checkAndDefer(lv, TerramityModMobEffects.DIZZY.get());
    }

    private static void checkAndDefer(LivingEntity lv, MobEffect effect) {
        if (lv.hasEffect(effect)) {
            TmEffectFixHelper.deferRemoveEffect(lv, effect);
        }
    }
}
