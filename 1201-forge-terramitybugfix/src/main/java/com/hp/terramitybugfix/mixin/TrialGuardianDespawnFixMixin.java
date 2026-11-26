package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import java.util.List;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.configuration.TerramityBossHealthConfigConfiguration;
import net.mcreator.terramity.entity.TrialGuardianEntity;
import net.mcreator.terramity.procedures.TrialGuardianDespawnProcedure;
import net.mcreator.terramity.procedures.TrialGuardianDespawnTwoProcedure;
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
 * 修复 TrialGuardianDespawnProcedure 多人联机误脱战问题：仅在 48 格内无其他存活战斗玩家时脱战。
 */
@Mixin(value = TrialGuardianDespawnProcedure.class, remap = false)
public abstract class TrialGuardianDespawnFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$multiplayerSafeGuardianDespawn(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof Player) || world == null || world.isClientSide()) {
            return;
        }
        if (!Boolean.TRUE.equals(TerramityBossHealthConfigConfiguration.BOSS_DESPAWN.get())) {
            return;
        }
        Vec3 center = new Vec3(x, y, z);
        List<TrialGuardianEntity> guardians = world.getEntitiesOfClass(
                TrialGuardianEntity.class,
                new AABB(center, center).inflate(24.0),
                Entity::isAlive
        );
        for (TrialGuardianEntity guardian : guardians) {
            TerramityMod.queueServerWork(20, () -> {
                if (!guardian.isAlive() || guardian.isRemoved()) {
                    return;
                }
                if (entity instanceof LivingEntity living && living.getHealth() > 0.0F && living.isAlive()) {
                    return;
                }
                if (TmWave3Helper.hasOtherAliveCombatPlayerNearby(world, guardian.position(), 48.0, entity)) {
                    return;
                }
                TrialGuardianDespawnTwoProcedure.execute(world, guardian.getX(), guardian.getY(), guardian.getZ());
                guardian.discard();
            });
        }
    }
}
