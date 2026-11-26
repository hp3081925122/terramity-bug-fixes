package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.HashSet;
import java.util.Set;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.CrescentMoonbladeProjectileProcedure;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复新月魔刃剑气（CrescentMoonbladeProjectileProcedure）：
 * 单 tick 内 30 个采样点增加命中实体 ID 去重与存活校验，并在递归排程前检查施法者有效性。
 */
@Mixin(value = CrescentMoonbladeProjectileProcedure.class, remap = false)
public abstract class CrescentMoonbladeProjectileFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$dedupArcHit(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixSwordProjectileMultiHit)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null) {
            return;
        }
        double nextIter = entity.getPersistentData().getDouble("moonbladeIteration") + 1.0;
        entity.getPersistentData().putDouble("moonbladeIteration", nextIter);

        double radius = 1.0;
        int particleNum = 30;
        double arcAngle = 200.0;
        double radYaw = Math.toRadians(entity.getPersistentData().getDouble("yaw") + 90.0);
        double radPitch = Math.toRadians((entity.getPersistentData().getDouble("pitch") + 90.0) * -1.0);
        DamageSource source = new DamageSource(
                world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.PLAYER_ATTACK),
                entity
        );
        Set<Integer> hitIds = new HashSet<>();

        for (int index = 0; index < particleNum; index++) {
            double radAngle = Math.toRadians(index * (arcAngle / particleNum));
            double vX = (Math.sin(radAngle) * Math.sin(radPitch) * Math.cos(radYaw) + Math.cos(radAngle) * Math.sin(radYaw)) * -1.0;
            double vY = Math.sin(radAngle) * Math.cos(radPitch);
            double vZ = Math.sin(radAngle) * Math.sin(radPitch) * Math.sin(radYaw) * -1.0 + Math.cos(radAngle) * Math.cos(radYaw);
            double xPos = x + radius * vX;
            double yPos = y + radius * vY;
            double zPos = z + radius * vZ;

            if (world instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(
                        nextIter >= 20.0 ? TerramityModParticleTypes.ANTIMATTER.get() : TerramityModParticleTypes.DARKNESS.get(),
                        xPos, yPos + 1.6, zPos, 1, 0.0, 0.0, 0.0, 0.0
                );
            }
            Vec3 center = new Vec3(xPos, yPos + 1.6, zPos);
            for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(0.5))) {
                if (target != entity && target.isAlive() && hitIds.add(target.getId())) {
                    target.hurt(source, 10.0F);
                }
            }
        }

        if (nextIter < 20.0 && !entity.isRemoved()) {
            double stepX = entity.getPersistentData().getDouble("lookX");
            double stepY = entity.getPersistentData().getDouble("lookY");
            double stepZ = entity.getPersistentData().getDouble("lookZ");
            TerramityMod.queueServerWork(1, () -> CrescentMoonbladeProjectileProcedure.execute(world, x + stepX, y + stepY, z + stepZ, entity));
        }
    }
}
