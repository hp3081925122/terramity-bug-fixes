package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.entity.GundalfEntity;
import net.mcreator.terramity.procedures.BombFlowerGundalfProjectileHitsBlockProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复甘道夫炸弹花弹射物（BombFlowerGundalfProjectileHitsBlockProcedure）伤害过滤为 LivingEntity 且 0 威力爆炸使用 ExplosionInteraction.NONE。
 */
@Mixin(value = BombFlowerGundalfProjectileHitsBlockProcedure.class, remap = false)
public abstract class BombFlowerGundalfExplosionFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeGundalfBombFlower(LevelAccessor world, double x, double y, double z, Entity immediatesourceentity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosiveProjectileNullOwner)) {
            return;
        }
        ci.cancel();
        if (immediatesourceentity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        immediatesourceentity.discard();
        Vec3 center = new Vec3(x, y, z);
        DamageSource src = new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.EXPLOSION));
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(2.0), LivingEntity::isAlive)) {
            if (!(target instanceof GundalfEntity)) {
                target.hurt(src, 50.0F);
            }
        }
        serverLevel.explode(null, x, y, z, 0.0F, Level.ExplosionInteraction.NONE);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 50, 2.0, 2.0, 2.0, 0.0);
    }
}
