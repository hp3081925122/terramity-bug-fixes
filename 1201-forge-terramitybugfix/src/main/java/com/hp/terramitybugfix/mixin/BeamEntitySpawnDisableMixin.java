package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.entity.FinalKamehamehaEntity;
import net.mcreator.terramity.entity.GalickGunEntity;
import net.mcreator.terramity.entity.SnifferKamehamehaEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 阻止 FinalKamehamehaEntity、GalickGunEntity、SnifferKamehamehaEntity 三种光束技能实体注册地表自然刷怪规则。
 */
@Mixin(value = {
        FinalKamehamehaEntity.class,
        GalickGunEntity.class,
        SnifferKamehamehaEntity.class
}, remap = false)
public abstract class BeamEntitySpawnDisableMixin {
    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$cancelBeamSpawnPlacement(CallbackInfo ci) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            ci.cancel();
        }
    }
}
