package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 4 种飞行生物（3 种仙灵与 Virtue）的匿名空中随机游荡 Goal：
 * 将原 ±16 立方体盲选点改为仅选取空气格落点，避免约半数选点落入地下实心岩石触发必败三维 A* 寻路。
 */
@Mixin(targets = {
        "net.mcreator.terramity.entity.BlueFairyEntity$1",
        "net.mcreator.terramity.entity.GreenFairyEntity$1",
        "net.mcreator.terramity.entity.PinkFairyEntity$1",
        "net.mcreator.terramity.entity.VirtueEntity$1"
})
public abstract class FlyingStrollSafeMixin extends RandomStrollGoal {
    protected FlyingStrollSafeMixin(PathfinderMob mob, double speed) {
        super(mob, speed);
    }

    @Inject(method = "getPosition", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$pickSafeAirTarget(CallbackInfoReturnable<Vec3> cir) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        cir.setReturnValue(TmWave3Helper.pickSafeAirStrollPos(this.mob));
    }
}
