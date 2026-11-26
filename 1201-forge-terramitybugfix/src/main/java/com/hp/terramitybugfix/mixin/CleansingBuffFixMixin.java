package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.ArrayList;
import java.util.List;
import net.mcreator.terramity.procedures.BuffEffectGhostlyProcedure;
import net.mcreator.terramity.procedures.CleansingBuffProcedure;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 CleansingBuffProcedure 误清全部有益 Buff 与冷却状态的问题，改为仅净化负面状态（HARMFUL）。
 */
@Mixin(value = CleansingBuffProcedure.class, remap = false)
public abstract class CleansingBuffFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$cleanseHarmfulOnlyBuff(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null) {
            return;
        }
        if (entity instanceof LivingEntity lv && !lv.level().isClientSide()) {
            List<MobEffect> toRemove = new ArrayList<>();
            for (MobEffectInstance inst : lv.getActiveEffects()) {
                if (inst.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                    toRemove.add(inst.getEffect());
                }
            }
            for (MobEffect effect : toRemove) {
                lv.removeEffect(effect);
            }
        }
        BuffEffectGhostlyProcedure.execute(world, x, y, z);
    }
}
