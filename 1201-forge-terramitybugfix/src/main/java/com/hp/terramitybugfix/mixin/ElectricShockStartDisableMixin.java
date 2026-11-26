package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.ElectricShockEffectEffectStartedappliedProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 禁用电击效果启动时的独立递归 queueServerWork 定时链（已由 ElectricShockMobEffectMixin 接管）。
 */
@Mixin(value = ElectricShockEffectEffectStartedappliedProcedure.class, remap = false)
public abstract class ElectricShockStartDisableMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$cancelLeakyElectricLoop(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            ci.cancel();
        }
    }
}
