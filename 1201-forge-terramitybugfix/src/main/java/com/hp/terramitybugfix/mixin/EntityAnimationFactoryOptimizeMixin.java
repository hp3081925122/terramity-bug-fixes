package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.EntityAnimationFactory;
import net.minecraftforge.event.entity.living.LivingEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.GeoEntity;

/**
 * 优化 GeckoLib 实体动画工厂（EntityAnimationFactory#onEntityTick）：
 * 对所有非 GeoEntity（所有原版与非 GeckoLib 模组生物）一次 instanceof 即刻短路，消除每 tick 45 次串联 instanceof 扫描。
 */
@Mixin(value = EntityAnimationFactory.class, remap = false)
public abstract class EntityAnimationFactoryOptimizeMixin {
    @Inject(method = "onEntityTick", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$shortCircuitNonGeoEntities(LivingEvent.LivingTickEvent event, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeGeoAnimationFactories)) {
            return;
        }
        if (event == null || !(event.getEntity() instanceof GeoEntity)) {
            ci.cancel();
        }
    }
}
