package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import java.util.List;
import net.mcreator.terramity.entity.ConjurlingEntity;
import net.mcreator.terramity.entity.EnchanterMerlinEntity;
import net.mcreator.terramity.entity.SorceressCirceEntity;
import net.mcreator.terramity.entity.StygianSoulEntity;
import net.mcreator.terramity.entity.TrialGuardianEntity;
import net.mcreator.terramity.procedures.StygianSoulEntityTickProcedure;
import net.mcreator.terramity.procedures.StygianSoulParticlesProcedure;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化并修复 StygianSoulEntityTickProcedure：
 * 1. 移除专用服务端高危的 Minecraft.getInstance() 旁观/创造检查，改用双端安全工具方法；
 * 2. 改为服务端每 5 tick 扫描一次最近存活 LivingEntity 锁定目标，每 tick 平滑追踪已锁定目标，避免 20Hz 全实体排序扫描。
 */
@Mixin(value = StygianSoulEntityTickProcedure.class, remap = false)
public abstract class StygianSoulTickOptimizeMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$optimizeStygianSoul(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof Mob soul) || world == null || world.isClientSide()) {
            return;
        }
        double timer = soul.getPersistentData().getDouble("timer") + 1.0;
        soul.getPersistentData().putDouble("timer", timer);

        LivingEntity currentTarget = soul.getTarget();
        if (currentTarget == null || !currentTarget.isAlive() || (soul.tickCount % 5) == 0) {
            Vec3 center = new Vec3(x, y, z);
            List<LivingEntity> list = world.getEntitiesOfClass(
                    LivingEntity.class,
                    new AABB(center, center).inflate(32.0),
                    e -> e.isAlive()
                            && !TmBugfixHelpers.isCreativeSafe(e)
                            && !TmBugfixHelpers.isSpectatorSafe(e)
                            && !(e instanceof TrialGuardianEntity)
                            && !(e instanceof SorceressCirceEntity)
                            && !(e instanceof EnchanterMerlinEntity)
                            && !(e instanceof ConjurlingEntity)
                            && !(e instanceof StygianSoulEntity)
            );
            LivingEntity closest = null;
            double bestSq = Double.MAX_VALUE;
            for (LivingEntity cand : list) {
                double dsq = cand.distanceToSqr(center);
                if (dsq < bestSq) {
                    bestSq = dsq;
                    closest = cand;
                }
            }
            if (closest != null) {
                soul.setTarget(closest);
                currentTarget = closest;
            }
        }

        if (currentTarget != null && currentTarget.isAlive()) {
            soul.setDeltaMovement(
                    (currentTarget.getX() - soul.getX()) * 0.05,
                    (currentTarget.getY() - soul.getY()) * 0.05,
                    (currentTarget.getZ() - soul.getZ()) * 0.05
            );
            soul.lookAt(EntityAnchorArgument.Anchor.EYES, currentTarget.position());
        }

        if (timer >= 150.0) {
            StygianSoulParticlesProcedure.execute(world, soul);
            soul.discard();
        }
    }
}
