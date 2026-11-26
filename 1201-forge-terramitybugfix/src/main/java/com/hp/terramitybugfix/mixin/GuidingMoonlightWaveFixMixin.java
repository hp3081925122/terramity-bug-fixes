package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.HashSet;
import java.util.Set;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.GuidingMoonlightProjectileProcedure;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化并修复 GuidingMoonlightProjectileProcedure：
 * 1. 用独立局部波次状态替代覆写实体 persistentData，防止连续挥击串位；
 * 2. 将每 tick 100~160 次独立实体扫描排序合并为单次包围盒查询 + 本帧命中去重，防止严重卡顿与多段瞬秒；
 * 3. 施法者死亡或切换维度时立即中止后续波次。
 */
@Mixin(value = GuidingMoonlightProjectileProcedure.class, remap = false)
public abstract class GuidingMoonlightWaveFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$optimizedMoonlightWave(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixSwordProjectileMultiHit)) {
            return;
        }
        ci.cancel();
        if (entity == null || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        double lookX = entity.getPersistentData().getDouble("lookX");
        double lookY = entity.getPersistentData().getDouble("lookY");
        double lookZ = entity.getPersistentData().getDouble("lookZ");
        double radYaw = Math.toRadians(entity.getPersistentData().getDouble("yaw") + 90.0);
        double radPitch = Math.toRadians((entity.getPersistentData().getDouble("pitch") + 90.0) * -1.0);
        runStep(serverLevel, serverLevel.dimension(), entity, x, y, z, lookX, lookY, lookZ, radYaw, radPitch, 1);
    }

    private static void runStep(
            ServerLevel level, ResourceKey<Level> dim, Entity caster,
            double x, double y, double z,
            double lookX, double lookY, double lookZ,
            double radYaw, double radPitch, int step
    ) {
        if (!caster.isAlive() || caster.isRemoved() || !caster.level().dimension().equals(dim)) {
            return;
        }
        double radius = 0.5 + step * 0.1;
        int particleCount = Math.min(48, 24 + step / 2);
        double arcAngle = 200.0;
        double minX = x - radius - 0.75;
        double maxX = x + radius + 0.75;
        double minY = y + 1.6 - radius - 0.75;
        double maxY = y + 1.6 + radius + 0.75;
        double minZ = z - radius - 0.75;
        double maxZ = z + radius + 0.75;

        double[] px = new double[particleCount];
        double[] py = new double[particleCount];
        double[] pz = new double[particleCount];
        for (int i = 0; i < particleCount; i++) {
            double radAngle = Math.toRadians(i * (arcAngle / particleCount));
            double vX = (Math.sin(radAngle) * Math.sin(radPitch) * Math.cos(radYaw) + Math.cos(radAngle) * Math.sin(radYaw)) * -1.0;
            double vY = Math.sin(radAngle) * Math.cos(radPitch);
            double vZ = Math.sin(radAngle) * Math.sin(radPitch) * Math.sin(radYaw) * -1.0 + Math.cos(radAngle) * Math.cos(radYaw);
            px[i] = x + radius * vX;
            py[i] = y + 1.6 + radius * vY;
            pz[i] = z + radius * vZ;
            level.sendParticles(TerramityModParticleTypes.BLUE_GLITTER.get(), px[i], py[i], pz[i], 1, 0.0, 0.0, 0.0, 0.0);
        }

        AABB broad = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
        DamageSource ds = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC), caster);
        Set<Integer> hitIds = new HashSet<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, broad)) {
            if (target == caster || !target.isAlive()) {
                continue;
            }
            AABB tBox = target.getBoundingBox().inflate(0.5);
            for (int i = 0; i < particleCount; i++) {
                if (tBox.contains(px[i], py[i], pz[i])) {
                    if (hitIds.add(target.getId())) {
                        target.hurt(ds, 15.0F);
                    }
                    break;
                }
            }
        }

        if (step < 60) {
            TerramityMod.queueServerWork(1, () -> runStep(level, dim, caster, x + lookX, y + lookY, z + lookZ, lookX, lookY, lookZ, radYaw, radPitch, step + 1));
        }
    }
}
