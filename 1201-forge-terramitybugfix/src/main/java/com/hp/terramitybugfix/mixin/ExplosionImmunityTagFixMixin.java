package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.entity.AntimatterBombEntityEntity;
import net.mcreator.terramity.entity.AntimatterSupernovaEntity;
import net.mcreator.terramity.entity.ApparitionEntity;
import net.mcreator.terramity.entity.BlackHoleBombEntityEntity;
import net.mcreator.terramity.entity.BlackHoleEntity;
import net.mcreator.terramity.entity.CrystalHeartRingEntity;
import net.mcreator.terramity.entity.GaiasGraceRingEntity;
import net.mcreator.terramity.entity.GuidedEnergyBlastProjectileEntity;
import net.mcreator.terramity.entity.HolyBeamEntity;
import net.mcreator.terramity.entity.MacroBlackHoleBombEntityEntity;
import net.mcreator.terramity.entity.MicroBlackHoleEntity;
import net.mcreator.terramity.entity.ShadowflameRingEntity;
import net.mcreator.terramity.entity.SpiritBombEntity;
import net.mcreator.terramity.entity.TGHandEntity;
import net.mcreator.terramity.entity.TrialGuardianEntity;
import net.mcreator.terramity.entity.UnholyBeamEntity;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 16 个爆炸免疫实体在 hurt 中仅判断 DamageTypes.EXPLOSION、漏判 DamageTypes.PLAYER_EXPLOSION 的问题（MCR-60）：
 * 在检查 DamageTypes.EXPLOSION 时改用 DamageTypeTags.IS_EXPLOSION，并排除可穿透无敌的伤害类型（如 /kill）。
 */
@Mixin(value = {
        AntimatterBombEntityEntity.class,
        AntimatterSupernovaEntity.class,
        ApparitionEntity.class,
        BlackHoleBombEntityEntity.class,
        BlackHoleEntity.class,
        CrystalHeartRingEntity.class,
        GaiasGraceRingEntity.class,
        GuidedEnergyBlastProjectileEntity.class,
        HolyBeamEntity.class,
        MacroBlackHoleBombEntityEntity.class,
        MicroBlackHoleEntity.class,
        ShadowflameRingEntity.class,
        SpiritBombEntity.class,
        TGHandEntity.class,
        TrialGuardianEntity.class,
        UnholyBeamEntity.class
})
public abstract class ExplosionImmunityTagFixMixin {
    @Redirect(
            method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/resources/ResourceKey;)Z"
            )
    )
    private boolean terramitybugfix$matchExplosionTagInHurt(DamageSource source, ResourceKey<DamageType> key) {
        if (key == DamageTypes.EXPLOSION
                && TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && source.is(DamageTypeTags.IS_EXPLOSION);
        }
        return source.is(key);
    }
}
