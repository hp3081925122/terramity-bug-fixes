package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截 45 个恒定缩放 Terramity 实体在 baseTick 窗口内的冗余 refreshDimensions()：
 * 仅在初始化完成且 Pose 与幼年状态均未变更时跳过，姿态切换或外部模组主动调用均完整放行。
 */
@Mixin(Entity.class)
public abstract class EntityRefreshDimensionsSkipMixin {
    @Unique
    private boolean terramitybugfix$dimCached;
    @Unique
    private Pose terramitybugfix$lastPose;
    @Unique
    private boolean terramitybugfix$lastBaby;

    @Inject(method = "refreshDimensions", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$skipRedundantBaseTickRefresh(CallbackInfo ci) {
        if (!TmWave3Helper.isInConstantDimBaseTick()) {
            return;
        }
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        Entity self = (Entity) (Object) this;
        Pose pose = self.getPose();
        boolean baby = self instanceof LivingEntity living && living.isBaby();
        if (this.terramitybugfix$dimCached
                && this.terramitybugfix$lastPose == pose
                && this.terramitybugfix$lastBaby == baby) {
            ci.cancel();
            return;
        }
        this.terramitybugfix$dimCached = true;
        this.terramitybugfix$lastPose = pose;
        this.terramitybugfix$lastBaby = baby;
    }
}
