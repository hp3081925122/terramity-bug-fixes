package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModEntities;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.PhasingOnEffectActiveTickProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复相位效果持续刻（PhasingOnEffectActiveTickProcedure）：
 * 1. 严格限定仅在服务端执行，杜绝客户端调用 TerramityMod.queueServerWork 导致的多人客户端内存泄漏；
 * 2. 改用前后 tick 水平位移差（x - xo / z - zo）判定移动，修复服务端玩家 deltaMovement 恒 0 失效的问题；
 * 3. 使用 entity.tickCount 替代易碰撞的持久化键 "timer"。
 */
@Mixin(value = PhasingOnEffectActiveTickProcedure.class, remap = false)
public abstract class PhasingTickSafeMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safePhasingTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        double dx = entity.getX() - entity.xo;
        double dz = entity.getZ() - entity.zo;
        boolean moved = (dx * dx + dz * dz) > 1.0e-4
                || entity.getDeltaMovement().x != 0.0
                || entity.getDeltaMovement().z != 0.0;
        if (!moved) {
            return;
        }
        int tick = entity.tickCount;
        if (tick % 5 == 0) {
            float yaw = entity.getYRot();
            float pitch = entity.getXRot();
            BlockPos spawnPos = BlockPos.containing(x, y, z);
            TerramityMod.queueServerWork(4, () -> {
                if (!serverLevel.isLoaded(spawnPos)) {
                    return;
                }
                Entity spawned = TerramityModEntities.APPARITION.get().spawn(serverLevel, spawnPos, MobSpawnType.MOB_SUMMONED);
                if (spawned != null) {
                    spawned.setYRot(yaw);
                    spawned.setYBodyRot(yaw);
                    spawned.setYHeadRot(yaw);
                    spawned.setXRot(pitch);
                    spawned.setDeltaMovement(0.0, 0.0, 0.0);
                }
            });
        } else if (tick % 2 == 0) {
            serverLevel.sendParticles(TerramityModParticleTypes.ANTIMATTER.get(), x, y + 1.1, z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }
}
