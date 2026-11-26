package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.entity.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 标记 Terramity 全部 45 个恒定尺寸 GeoEntity 的 baseTick 执行窗口，
 * 配合 EntityRefreshDimensionsSkipMixin 跳过其每 tick 双端无条件触发的冗余 refreshDimensions() 调用。
 */
@Mixin(value = {
        AntimatterBombEntityEntity.class,
        AntimatterSupernovaEntity.class,
        ApparitionEntity.class,
        BlackHoleBombEntityEntity.class,
        BlackHoleEntity.class,
        BlueFairyEntity.class,
        ConjurlingEntity.class,
        CrystalHeartRingEntity.class,
        DecoyEntity.class,
        DungeonEffigyEntity.class,
        DungeonSentryEntity.class,
        DuskrokEntity.class,
        EchoBugEntity.class,
        EliteSkeletonEntity.class,
        EnchanterMerlinEntity.class,
        FinalKamehamehaEntity.class,
        GaiasGraceRingEntity.class,
        GalickGunEntity.class,
        GatmancerEntity.class,
        GnomeEntity.class,
        GobEntity.class,
        GreenFairyEntity.class,
        GuidedEnergyBlastProjectileEntity.class,
        GundalfEntity.class,
        HellrokEntity.class,
        HolyBeamEntity.class,
        MacroBlackHoleBombEntityEntity.class,
        MegabiteEntity.class,
        MicroBlackHoleEntity.class,
        PinkFairyEntity.class,
        RoyalGnomeEntity.class,
        ShadowflameRingEntity.class,
        SimpleTurretEntity.class,
        SnifferKamehamehaEntity.class,
        SorceressCirceEntity.class,
        SpiritBombEntity.class,
        StygianSoulEntity.class,
        SuperSnifferEntity.class,
        TGHandEntity.class,
        ThunkerEntity.class,
        TrialGuardianEntity.class,
        UltraSnifferEntity.class,
        UnholyBeamEntity.class,
        UvogreEntity.class,
        VirtueEntity.class
})
public abstract class EntityBaseTickFlagMixin {
    @Inject(method = "baseTick", at = @At("HEAD"))
    private void terramitybugfix$enterBaseTick(CallbackInfo ci) {
        TmWave3Helper.enterConstantDimBaseTick();
    }

    @Inject(method = "baseTick", at = @At("RETURN"))
    private void terramitybugfix$exitBaseTick(CallbackInfo ci) {
        TmWave3Helper.exitConstantDimBaseTick();
    }
}
