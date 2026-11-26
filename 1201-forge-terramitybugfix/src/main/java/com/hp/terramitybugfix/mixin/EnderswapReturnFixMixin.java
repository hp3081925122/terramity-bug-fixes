package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.procedures.EnderswapProcProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 EnderswapProcProcedure 100 tick 回传缺陷：
 * 校验双方均存活未移除且处于同一维度，避免把跨维度或复活回家的玩家硬拉至死亡点/异维度坐标，并修复音效 Z 坐标错写。
 */
@Mixin(value = EnderswapProcProcedure.class, remap = false)
public abstract class EnderswapReturnFixMixin {
    private static final ResourceLocation TELEPORT_SOUND = new ResourceLocation("minecraft", "entity.enderman.teleport");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeEnderswapReturn(LevelAccessor world, Entity entity, Entity sourceentity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || sourceentity == null || world == null || world.isClientSide()) {
            return;
        }
        if (!entity.isAlive() || entity.isRemoved() || !sourceentity.isAlive() || sourceentity.isRemoved()) {
            return;
        }
        if (!entity.level().dimension().equals(sourceentity.level().dimension())) {
            return;
        }

        double targetX = entity.getX();
        double targetY = entity.getY();
        double targetZ = entity.getZ();
        double shooterX = sourceentity.getX();
        double shooterY = sourceentity.getY();
        double shooterZ = sourceentity.getZ();

        sourceentity.teleportTo(targetX, targetY, targetZ);
        if (sourceentity instanceof ServerPlayer sp) {
            sp.connection.teleport(targetX, targetY, targetZ, sourceentity.getYRot(), sourceentity.getXRot());
        }
        sourceentity.resetFallDistance();
        sourceentity.hurtMarked = true;

        entity.teleportTo(shooterX, shooterY, shooterZ);
        if (entity instanceof ServerPlayer sp) {
            sp.connection.teleport(shooterX, shooterY, shooterZ, entity.getYRot(), entity.getXRot());
        }
        entity.resetFallDistance();
        entity.hurtMarked = true;

        TmWave3Helper.playSoundServer(world, entity.getX(), entity.getY(), entity.getZ(), TELEPORT_SOUND, SoundSource.NEUTRAL, 1.0F, 1.0F);
        TmWave3Helper.playSoundServer(world, sourceentity.getX(), sourceentity.getY(), sourceentity.getZ(), TELEPORT_SOUND, SoundSource.NEUTRAL, 1.0F, 1.0F);

        if (entity instanceof LivingEntity lv) {
            lv.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12, 0, false, false));
        }
        if (sourceentity instanceof LivingEntity lv) {
            lv.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12, 0, false, false));
        }
    }
}
