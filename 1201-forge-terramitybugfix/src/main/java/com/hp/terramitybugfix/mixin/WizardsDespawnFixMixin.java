package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import java.util.List;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.configuration.TerramityBossHealthConfigConfiguration;
import net.mcreator.terramity.entity.EnchanterMerlinEntity;
import net.mcreator.terramity.entity.GundalfEntity;
import net.mcreator.terramity.entity.SorceressCirceEntity;
import net.mcreator.terramity.procedures.WizardsDespawnProcedure;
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
 * 修复 WizardsDespawnProcedure 多人联机误脱战问题：仅在 Boss 48 格内已无其他存活战斗玩家时脱战。
 */
@Mixin(value = WizardsDespawnProcedure.class, remap = false)
public abstract class WizardsDespawnFixMixin {
    private static final ResourceLocation MAGIC_SOUND = new ResourceLocation("terramity", "generic_magic");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$multiplayerSafeWizardsDespawn(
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
                e -> e.isAlive() && (e instanceof GundalfEntity || e instanceof EnchanterMerlinEntity || e instanceof SorceressCirceEntity)
        );
        for (LivingEntity boss : bosses) {
            TerramityMod.queueServerWork(10, () -> {
                if (!boss.isAlive() || boss.isRemoved()) {
                    return;
                }
                if (entity instanceof LivingEntity living && living.getHealth() > 0.0F && living.isAlive()) {
                    return;
                }
                if (TmWave3Helper.hasOtherAliveCombatPlayerNearby(world, boss.position(), 48.0, entity)) {
                    return;
                }
                TmWave3Helper.playSoundServer(world, boss.getX(), boss.getY(), boss.getZ(), MAGIC_SOUND, SoundSource.NEUTRAL, 5.0F, 1.0F);
                boss.discard();
            });
        }
    }
}
