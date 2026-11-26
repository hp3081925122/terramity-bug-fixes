package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.DecoyDeathTimeIsReachedProcedure;
import net.mcreator.terramity.procedures.DecoyOnEntityTickUpdateProcedure;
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
 * 优化 DecoyOnEntityTickUpdateProcedure：仅服务端每 5 tick 查询周围 Mob 拉仇恨，消除 20Hz 全实体扫描与流排序。
 */
@Mixin(value = DecoyOnEntityTickUpdateProcedure.class, remap = false)
public abstract class DecoyTickOptimizeMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$optimizeDecoyTick(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity decoy) || world == null || world.isClientSide()) {
            return;
        }
        if ((decoy.tickCount % 5) == 0) {
            Vec3 center = new Vec3(x, y, z);
            for (Mob mob : world.getEntitiesOfClass(Mob.class, new AABB(center, center).inflate(16.0))) {
                if (mob != decoy && mob.isAlive()) {
                    mob.setTarget(decoy);
                }
            }
        }
        double timer = decoy.getPersistentData().getDouble("timer") + 1.0;
        decoy.getPersistentData().putDouble("timer", timer);
        if (timer > 200.0) {
            DecoyDeathTimeIsReachedProcedure.execute(world, x, y, z);
            decoy.discard();
        }
    }
}
