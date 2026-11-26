package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import java.util.List;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.configuration.TerramityBossHealthConfigConfiguration;
import net.mcreator.terramity.entity.SuperSnifferEntity;
import net.mcreator.terramity.entity.UltraSnifferEntity;
import net.mcreator.terramity.procedures.SuperSnifferDespawnProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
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
 * 修复 SuperSnifferDespawnProcedure 多人联机误脱战问题：
 * 原代码在任意一名玩家死亡后即无条件移除 Boss，现改为检查 Boss 48 格内是否已无其他存活战斗玩家后再脱战。
 */
@Mixin(value = SuperSnifferDespawnProcedure.class, remap = false)
public abstract class SuperSnifferDespawnFixMixin {
    private static final ResourceLocation WARP_SOUND = new ResourceLocation("terramity", "super_sniffer_warp");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$multiplayerSafeSnifferDespawn(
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
        List<LivingEntity> bosses = world.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(center, center).inflate(32.0),
                e -> e.isAlive() && (e instanceof SuperSnifferEntity || e instanceof UltraSnifferEntity)
        );
        for (LivingEntity boss : bosses) {
            TerramityMod.queueServerWork(20, () -> {
                if (!boss.isAlive() || boss.isRemoved()) {
                    return;
                }
                if (entity instanceof LivingEntity living && living.getHealth() > 0.0F && living.isAlive()) {
                    return;
                }
                if (TmWave3Helper.hasOtherAliveCombatPlayerNearby(world, boss.position(), 48.0, entity)) {
                    return;
                }
                TmWave3Helper.playSoundServer(world, boss.getX(), boss.getY(), boss.getZ(), WARP_SOUND, SoundSource.NEUTRAL, 6.0F, 1.0F);
                boss.discard();
            });
        }
    }
}
