package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.SteadyPendantWhileBaubleIsEquippedTickProcedure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 SteadyPendantWhileBaubleIsEquippedTickProcedure：
 * 1. 基于真实水平位移判定静止，修复服务端疾跑时仍自动回血的问题；
 * 2. 节流为每 10 tick 通过 heal(0.5F) 回复半颗心/秒，避免每 tick 写血量与每 tick 发粒子包。
 */
@Mixin(value = SteadyPendantWhileBaubleIsEquippedTickProcedure.class, remap = false)
public abstract class SteadyPendantFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$throttledRealSteadyHeal(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity lv) || !(world instanceof ServerLevel serverLevel) || !lv.isAlive()) {
            return;
        }
        if ((lv.tickCount % 10) != 0) {
            return;
        }
        double dx = Math.abs(lv.getX() - lv.xo);
        double dz = Math.abs(lv.getZ() - lv.zo);
        if (dx < 0.005 && dz < 0.005 && lv.getHealth() > 0.0F) {
            if (lv.getHealth() < lv.getMaxHealth()) {
                lv.heal(0.5F);
            }
            serverLevel.sendParticles(TerramityModParticleTypes.POISON_GLITTER.get(), x, y + 1.0, z, 2, 0.25, 0.45, 0.25, 0.075);
        }
    }
}
