package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.entity.UltraSnifferEntity;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.TeleportMathProcedure;
import net.mcreator.terramity.procedures.UltraSnifferDeathProcProcedure;
import net.mcreator.terramity.procedures.UltraSnifferStompEffectProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 UltraSnifferDeathProcProcedure 二阶段转场软锁与可重复触发缺陷：
 * 放行 /kill 与虚空伤害、增加 tm_transforming 幂等锁、将永久无敌/定身改为有限时长，并在所有延时回调中检查存活状态。
 */
@Mixin(value = UltraSnifferDeathProcProcedure.class, remap = false)
public abstract class UltraSnifferDeathPhaseFixMixin {
    private static final ResourceLocation TELEPORT_SOUND = new ResourceLocation("terramity", "ultra_sniffer_teleport");
    private static final ResourceLocation THUD_SOUND = new ResourceLocation("terramity", "massive_thud");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$safeUltraSnifferPhaseTwo(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof UltraSnifferEntity ultra) || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (event instanceof LivingDeathEvent lde && lde.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (Boolean.TRUE.equals(ultra.getEntityData().get(UltraSnifferEntity.DATA_phase_two))) {
            return;
        }
        if (ultra.getPersistentData().getBoolean("tm_transforming")) {
            if (event != null && event.isCancelable()) {
                event.setCanceled(true);
            } else if (event != null && event.hasResult()) {
                event.setResult(Event.Result.DENY);
            }
            ultra.setHealth(1.0F);
            return;
        }

        if (event != null && event.isCancelable()) {
            event.setCanceled(true);
        } else if (event != null && event.hasResult()) {
            event.setResult(Event.Result.DENY);
        }
        ultra.getPersistentData().putBoolean("tm_transforming", true);
        ultra.setHealth(1.0F);
        ultra.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 220, 255, true, false));
        ultra.addEffect(new MobEffectInstance(TerramityModMobEffects.ENTITY_ATTACKING.get(), 220, 0, true, false));
        ultra.setAnimation("transformation");

        RandomSource rand = RandomSource.create();
        int boltCount = Mth.nextInt(rand, 25, 30);
        for (int i = 0; i < boltCount; i++) {
            TerramityMod.queueServerWork(Mth.nextInt(rand, 40, 380), () -> {
                if (!ultra.isAlive() || ultra.isRemoved()) {
                    return;
                }
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
                if (bolt != null) {
                    RandomSource r = RandomSource.create();
                    bolt.moveTo(Vec3.atBottomCenterOf(BlockPos.containing(x + Mth.nextDouble(r, -96.0, 96.0), y, z + Mth.nextDouble(r, -96.0, 96.0))));
                    bolt.setVisualOnly(true);
                    serverLevel.addFreshEntity(bolt);
                }
            });
        }

        TerramityMod.queueServerWork(34, () -> {
            if (!ultra.isAlive() || ultra.isRemoved()) {
                return;
            }
            ultra.getEntityData().set(UltraSnifferEntity.DATA_spawning, true);
            UltraSnifferStompEffectProcedure.execute(serverLevel, x, y, z, ultra);
        });

        TerramityMod.queueServerWork(45, () -> {
            if (!ultra.isAlive() || ultra.isRemoved()) {
                return;
            }
            Vec3 center = new Vec3(x, y, z);
            for (Player player : serverLevel.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(18.0))) {
                player.addEffect(new MobEffectInstance(TerramityModMobEffects.TREMOR.get(), 50, 0, true, false));
            }
            ultra.setInvisible(true);
            ultra.setNoGravity(true);
            ultra.teleportTo(ultra.getX(), ultra.getY() + 30.0, ultra.getZ());
        });

        TerramityMod.queueServerWork(95, () -> {
            if (!ultra.isAlive() || ultra.isRemoved()) {
                return;
            }
            ultra.setInvisible(false);
            ultra.setNoGravity(false);
            ultra.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 4, true, false));
            ultra.setTexture("ultra_sniffer_ultra");
            TmWave3Helper.playSoundServer(serverLevel, ultra.getX(), ultra.getY(), ultra.getZ(), TELEPORT_SOUND, SoundSource.NEUTRAL, 4.0F, 1.0F);
            TeleportMathProcedure.execute(serverLevel, ultra);
            ultra.teleportTo(ultra.getX(), ultra.getY() + 30.0, ultra.getZ());
        });

        TerramityMod.queueServerWork(103, () -> {
            if (ultra.isAlive() && !ultra.isRemoved()) {
                ultra.setDeltaMovement(0.0, -40.0, 0.0);
            }
        });

        TerramityMod.queueServerWork(105, () -> {
            if (!ultra.isAlive() || ultra.isRemoved()) {
                return;
            }
            ultra.getEntityData().set(UltraSnifferEntity.DATA_phase_two, true);
            Vec3 center = new Vec3(x, y, z);
            for (Player player : serverLevel.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(18.0))) {
                player.addEffect(new MobEffectInstance(TerramityModMobEffects.TREMBLING.get(), 30, 0, true, false));
            }
            TmWave3Helper.playSoundServer(serverLevel, ultra.getX(), ultra.getY(), ultra.getZ(), THUD_SOUND, SoundSource.NEUTRAL, 4.0F, 1.0F);
            ultra.getEntityData().set(UltraSnifferEntity.DATA_spawning, false);
            UltraSnifferStompEffectProcedure.execute(serverLevel, x, y, z, ultra);
        });

        TerramityMod.queueServerWork(180, () -> {
            ultra.getPersistentData().remove("tm_transforming");
            if (!ultra.isAlive() || ultra.isRemoved()) {
                return;
            }
            ultra.setInvisible(false);
            ultra.setNoGravity(false);
            ultra.removeEffect(MobEffects.REGENERATION);
            ultra.removeEffect(MobEffects.DAMAGE_RESISTANCE);
            ultra.removeEffect(TerramityModMobEffects.ENTITY_ATTACKING.get());
        });
    }
}
