package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.entity.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 统一加固 Terramity 全部 36 种 AbstractArrow 弹射物实体：
 * 1. 服务端强制最大存活时长（按弹种 80/120/160/200/400 tick），根治飞行/插地弹射物永久驻留泄漏；
 * 2. 修复 doPostHurtEffects 中 setArrowCount(getArrowCount() - 1) 下溢为 -1 的缺陷，钳制下限为 0；
 * 3. 修复 getPickupItem 直接返回静态单例 PROJECTILE_ITEM 引用，改为返回 .copy() 防止全局静态物品栈被修改或清空。
 */
@Mixin(value = {
        AntiGravityRoundProjectileProjectileEntity.class,
        AntimatterRoundProjectileProjectileEntity.class,
        BombFlowerGundalfEntity.class,
        BombFlowerItemProjectileEntity.class,
        CopperRoundProjectileProjectileEntity.class,
        DaemoniumShotshellProjectileProjectileEntity.class,
        DartEntity.class,
        DimliteRoundProjectileProjectileEntity.class,
        EnderswapProjectileProjectileEntity.class,
        ExodiumRoundProjectileEntity.class,
        FireballProjectileProjectileEntity.class,
        FlareGunProjectileProjectileEntity.class,
        GoldRoundProjectileProjectileEntity.class,
        GunkshotProjectileProjectileEntity.class,
        HellfirePelletEntity.class,
        HolyRoundAOEEntity.class,
        HolyRoundProjectileNoGravityEntity.class,
        HolyRoundProjectileProjectileEntity.class,
        IceCubeEntity.class,
        LaserProjectileEntity.class,
        LightningBoltEntity.class,
        MeteorEntity.class,
        OnyxBlastProjectileProjectileEntity.class,
        PlaguePelletEntity.class,
        RazorLeafEntity.class,
        RocketProjectileEntity.class,
        SafeMeteorEntity.class,
        SafeRocketProjectileEntity.class,
        ShadowflameBulletProjectileEntity.class,
        ShockBoltEntity.class,
        SoulLaserProjectileEntity.class,
        SoulshotProjectileProjectileEntity.class,
        SuppressedGoldRoundProjectileEntity.class,
        ThrowingBombProjectileEntity.class,
        UnholyLanceProjectileEntity.class,
        WaterBlastProjectileEntity.class
})
public abstract class ProjectileCommonSafetyMixin extends AbstractArrow {
    protected ProjectileCommonSafetyMixin(EntityType<? extends AbstractArrow> type, Level level) {
        super(type, level);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void terramitybugfix$enforceMaxLifetime(CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        if (this.pickup != AbstractArrow.Pickup.DISALLOWED) {
            this.pickup = AbstractArrow.Pickup.DISALLOWED;
        }
        if (this.level().isClientSide() || this.isRemoved()) {
            return;
        }
        int maxTicks;
        Object self = this;
        if (self instanceof FireballProjectileProjectileEntity
                || self instanceof OnyxBlastProjectileProjectileEntity
                || self instanceof RazorLeafEntity) {
            maxTicks = 80;
        } else if (self instanceof AntiGravityRoundProjectileProjectileEntity
                || self instanceof LaserProjectileEntity) {
            maxTicks = 120;
        } else if (self instanceof EnderswapProjectileProjectileEntity) {
            maxTicks = 160;
        } else if (self instanceof UnholyLanceProjectileEntity) {
            maxTicks = 400;
        } else {
            maxTicks = 200;
        }
        if (this.tickCount >= maxTicks) {
            this.discard();
        }
    }

    @Inject(method = "doPostHurtEffects", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$clampArrowCount(LivingEntity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        super.doPostHurtEffects(entity);
        entity.setArrowCount(Math.max(0, entity.getArrowCount() - 1));
        ci.cancel();
    }

    @Inject(method = "getPickupItem", at = @At("RETURN"), cancellable = true)
    private void terramitybugfix$copyPickupItem(CallbackInfoReturnable<ItemStack> cir) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ItemStack ret = cir.getReturnValue();
        if (ret != null && !ret.isEmpty()) {
            cir.setReturnValue(ret.copy());
        }
    }
}
