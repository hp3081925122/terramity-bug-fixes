package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import java.util.List;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.configuration.TerramityBossHealthConfigConfiguration;
import net.mcreator.terramity.entity.GobEntity;
import net.mcreator.terramity.procedures.GobDeathTimeIsReachedProcedure;
import net.mcreator.terramity.procedures.GobThisEntityKillsAnotherOneProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 GobThisEntityKillsAnotherOneProcedure 致命漏洞：
 * 原代码错误调用 sourceentity.discard()，当任意玩家在戈布 24 格内死于 PvP 或其他实体击杀时，会直接把击杀者玩家从世界强制删除。
 * 修复为：仅在戈布 48 格内已无其他存活战斗玩家时，正确脱战并移除戈布实体本身（gob.discard()）。
 */
@Mixin(value = GobThisEntityKillsAnotherOneProcedure.class, remap = false)
public abstract class GobKillFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$fixGobDespawnTarget(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(entity instanceof Player)) {
            return;
        }
        if (!Boolean.TRUE.equals(TerramityBossHealthConfigConfiguration.BOSS_DESPAWN.get())) {
            return;
        }
        Vec3 center = new Vec3(x, y, z);
        List<GobEntity> gobs = world.getEntitiesOfClass(GobEntity.class, new AABB(center, center).inflate(24.0), Entity::isAlive);
        for (GobEntity gob : gobs) {
            TerramityMod.queueServerWork(20, () -> {
                if (!gob.isAlive() || gob.isRemoved()) {
                    return;
                }
                if (entity instanceof LivingEntity living && living.getHealth() > 0.0F && living.isAlive()) {
                    return;
                }
                if (TmWave3Helper.hasOtherAliveCombatPlayerNearby(world, gob.position(), 48.0, entity)) {
                    return;
                }
                GobDeathTimeIsReachedProcedure.execute(world, gob.getX(), gob.getY(), gob.getZ());
                if (!gob.level().isClientSide()) {
                    gob.discard();
                }
            });
        }
    }
}
