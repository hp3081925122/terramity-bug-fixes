package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.entity.SuperSnifferEntity;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.SnifferDeathProcProcedure;
import net.mcreator.terramity.procedures.TeleportMathProcedure;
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
 * 修复 SnifferDeathProcProcedure 二阶段转场软锁与可重复触发缺陷：
 * 1. 放行 /kill 与虚空伤害（BYPASSES_INVULNERABILITY）；
 * 2. 增加 tm_transforming 幂等锁，防止转场期间反复被打死叠加多轮延时任务；
 * 3. 将无限时长（-1）的无敌抗性与定身改为有限时长（240 tick），防止中途卸载或停服导致 Boss 永久无敌僵直；
 * 4. 所有延时回调校验 Boss 仍存活未移除。
 */
@Mixin(value = SnifferDeathProcProcedure.class, remap = false)
public abstract class SnifferDeathPhaseFixMixin {
    private static final ResourceLocation RANDOM_SOUND = new ResourceLocation("terramity", "super_sniffer_random");
    private static final ResourceLocation PHASE_SOUND = new ResourceLocation("terramity", "super_sniffer_phase_transition");
    private static final ResourceLocation WARP_SOUND = new ResourceLocation("terramity", "super_sniffer_warp");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$safeSnifferPhaseTwo(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof SuperSnifferEntity sniffer) || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (event instanceof LivingDeathEvent lde && lde.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (Boolean.TRUE.equals(sniffer.getEntityData().get(SuperSnifferEntity.DATA_phase_two))) {
            return;
        }
        // 已处于转场过程中时仅保底拦截致命伤，不重复调度二阶段动画与雷击
        if (sniffer.getPersistentData().getBoolean("tm_transforming")) {
            if (event != null && event.isCancelable()) {
                event.setCanceled(true);
            } else if (event != null && event.hasResult()) {
                event.setResult(Event.Result.DENY);
            }
            sniffer.setHealth(1.0F);
            return;
        }

        if (event != null && event.isCancelable()) {
            event.setCanceled(true);
        } else if (event != null && event.hasResult()) {
            event.setResult(Event.Result.DENY);
        }
        sniffer.getPersistentData().putBoolean("tm_transforming", true);
        sniffer.setHealth(1.0F);
        // 使用 240 tick 有限时长替代 -1 永久效果，确保任何异常重载后均可自动恢复
        sniffer.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 255, true, false));
        sniffer.addEffect(new MobEffectInstance(TerramityModMobEffects.ENTITY_ATTACKING.get(), 240, 0, true, false));
        sniffer.setAnimation("transformation");

        RandomSource rand = RandomSource.create();
        int boltCount = Mth.nextInt(rand, 12, 15);
        for (int i = 0; i < boltCount; i++) {
            TerramityMod.queueServerWork(Mth.nextInt(rand, 40, 150), () -> {
                if (!sniffer.isAlive() || sniffer.isRemoved()) {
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

        TerramityMod.queueServerWork(40, () -> {
            if (!sniffer.isAlive() || sniffer.isRemoved()) {
                return;
            }
            Vec3 center = new Vec3(x, y, z);
            for (Player player : serverLevel.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(18.0))) {
                player.addEffect(new MobEffectInstance(TerramityModMobEffects.TREMOR.get(), 142, 0, true, false));
            }
        });

        TerramityMod.queueServerWork(76, () -> {
            if (!sniffer.isAlive() || sniffer.isRemoved()) {
                return;
            }
            TmWave3Helper.playSoundServer(serverLevel, x, y, z, RANDOM_SOUND, SoundSource.NEUTRAL, 4.0F, 1.0F);
            serverLevel.sendParticles(TerramityModParticleTypes.HOLY_GLINT.get(), sniffer.getX(), sniffer.getY() + 3.3, sniffer.getZ(), 15, 0.3, 0.3, 0.1, Mth.nextDouble(RandomSource.create(), 0.3, 0.4));
        });

        TerramityMod.queueServerWork(108, () -> {
            if (!sniffer.isAlive() || sniffer.isRemoved()) {
                return;
            }
            serverLevel.sendParticles(TerramityModParticleTypes.HOLY_GLINT.get(), sniffer.getX(), sniffer.getY() + 3.3, sniffer.getZ(), 15, 0.3, 0.3, 0.1, Mth.nextDouble(RandomSource.create(), 0.3, 0.4));
        });

        TerramityMod.queueServerWork(162, () -> {
            if (!sniffer.isAlive() || sniffer.isRemoved()) {
                return;
            }
            sniffer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 4, true, false));
            Vec3 center = new Vec3(x, y, z);
            for (Player player : serverLevel.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(18.0))) {
                player.addEffect(new MobEffectInstance(TerramityModMobEffects.TREMBLING.get(), 30, 0, true, false));
            }
            sniffer.getEntityData().set(SuperSnifferEntity.DATA_phase_two, true);
            sniffer.setTexture("super_sniffer_super");
            TmWave3Helper.playSoundServer(serverLevel, x, y, z, PHASE_SOUND, SoundSource.NEUTRAL, 4.0F, 1.0F);
            serverLevel.sendParticles(TerramityModParticleTypes.HOLY_GLINT.get(), sniffer.getX(), sniffer.getY() + 3.3, sniffer.getZ(), 25, 0.3, 0.3, 0.1, Mth.nextDouble(RandomSource.create(), 0.3, 0.4));
        });

        TerramityMod.queueServerWork(192, () -> {
            if (!sniffer.isAlive() || sniffer.isRemoved()) {
                return;
            }
            TmWave3Helper.playSoundServer(serverLevel, x, y, z, WARP_SOUND, SoundSource.HOSTILE, 2.0F, 1.0F);
            TeleportMathProcedure.execute(serverLevel, sniffer);
        });

        TerramityMod.queueServerWork(210, () -> {
            sniffer.getPersistentData().remove("tm_transforming");
            if (!sniffer.isAlive() || sniffer.isRemoved()) {
                return;
            }
            sniffer.removeEffect(MobEffects.REGENERATION);
            sniffer.removeEffect(MobEffects.DAMAGE_RESISTANCE);
            sniffer.removeEffect(TerramityModMobEffects.ENTITY_ATTACKING.get());
        });
    }
}
