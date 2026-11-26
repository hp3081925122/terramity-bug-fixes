package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.HolyRoundAOEProjectileHitsLivingEntityProcedure;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化并修复 HolyRoundAOEProjectileHitsLivingEntityProcedure：
 * 原代码对周围每个目标外层套 10 次重复循环以 0.2 步长发粒子（且同坐标时除零 NaN），单发可瞬间炸出数万粒子包。
 * 改为单次线性插值粒子链（步长 0.5 格，单链最多 30 粒子），并完整保留亡灵 20 点/普通 10 点能量伤害与燃烧。
 */
@Mixin(value = HolyRoundAOEProjectileHitsLivingEntityProcedure.class, remap = false)
public abstract class HolyRoundAoeFixMixin {
    private static final ResourceLocation ENERGY_DAMAGE = new ResourceLocation("terramity", "energy");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$cleanHolyChainAoe(
            LevelAccessor world, double x, double y, double z, Entity entity, Entity immediatesourceentity, Entity sourceentity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || immediatesourceentity == null || sourceentity == null || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        DamageSource ds = new DamageSource(
                serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, ENERGY_DAMAGE)),
                sourceentity
        );
        boolean shooterAlive = sourceentity instanceof LivingEntity sl && sl.getHealth() > 0.0F;
        if (shooterAlive) {
            Vec3 center = new Vec3(x, y, z);
            Vec3 from = new Vec3(entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ());
            for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(15.0))) {
                if (target == sourceentity || target == immediatesourceentity || target == entity || !target.isAlive()) {
                    continue;
                }
                Vec3 to = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ());
                double dist = from.distanceTo(to);
                if (dist > 0.1) {
                    int steps = Math.min(30, Math.max(2, (int) (dist * 2.0)));
                    for (int i = 1; i <= steps; i++) {
                        double t = (double) i / steps;
                        serverLevel.sendParticles(
                                TerramityModParticleTypes.HOLY_GLINT.get(),
                                from.x + (to.x - from.x) * t,
                                from.y + (to.y - from.y) * t,
                                from.z + (to.z - from.z) * t,
                                1, 0.0, 0.0, 0.0, 0.0
                        );
                    }
                }
                if (target.getMobType() == MobType.UNDEAD) {
                    target.hurt(ds, 20.0F);
                    target.setSecondsOnFire(6);
                } else {
                    target.hurt(ds, 10.0F);
                }
            }
        }
        if (entity instanceof LivingEntity direct && direct.getMobType() == MobType.UNDEAD) {
            direct.hurt(ds, 20.0F);
            direct.setSecondsOnFire(6);
        }
    }
}
