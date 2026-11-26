package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.configuration.TerramityBossHealthConfigConfiguration;
import net.mcreator.terramity.entity.TrialGuardianEntity;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.TrialGuardianAttackExplodeProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复试炼守卫自爆技能（TrialGuardianAttackExplodeProcedure）：
 * 1. 二阶段延迟爆炸前校验 Boss 仍存活（原版一阶段判断了血量但二阶段漏判，死亡后仍会原地炸毁地形）；
 * 2. 爆炸尊重 MOB_GRIEFING 与原版 mobGriefing 游戏规则，且伤害仅针对 LivingEntity 不抹除掉落物。
 */
@Mixin(value = TrialGuardianAttackExplodeProcedure.class, remap = false)
public abstract class TrialGuardianExplodeFixMixin {
    private static final ResourceLocation SOUND_SLIDE = new ResourceLocation("terramity", "stone_slide");
    private static final ResourceLocation SOUND_ALARM = new ResourceLocation("terramity", "trial_guardian_alarm");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeGuardianExplode(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(TerramityModMobEffects.ENTITY_ATTACKING.get(), 80, 10000, false, false));
        }
        playSound(serverLevel, BlockPos.containing(x, y, z), SOUND_SLIDE, 1.0F);

        TerramityMod.queueServerWork(15, () -> {
            if (!entity.isAlive() || entity.isRemoved()) {
                return;
            }
            boolean phase2 = entity instanceof TrialGuardianEntity tg && Boolean.TRUE.equals(tg.getEntityData().get(TrialGuardianEntity.DATA_phase2));
            Vec3 center = new Vec3(x, y, z);
            for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(20.0), LivingEntity::isAlive)) {
                if (target != entity) {
                    target.addEffect(new MobEffectInstance(
                            phase2 ? TerramityModMobEffects.TREMOR.get() : TerramityModMobEffects.TREMBLING.get(),
                            50, 0
                    ));
                }
            }
            playSound(serverLevel, BlockPos.containing(x, y, z), SOUND_ALARM, 2.0F);
        });

        TerramityMod.queueServerWork(60, () -> {
            if (!entity.isAlive() || entity.isRemoved()) {
                return;
            }
            boolean phase2 = entity instanceof TrialGuardianEntity tg && Boolean.TRUE.equals(tg.getEntityData().get(TrialGuardianEntity.DATA_phase2));
            boolean canBreak = Boolean.TRUE.equals(TerramityBossHealthConfigConfiguration.MOB_GRIEFING.get())
                    && serverLevel.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
            Level.ExplosionInteraction mode = canBreak ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE;

            serverLevel.sendParticles(TerramityModParticleTypes.STYGIAN_PARTICLE.get(), x, y + 1.8, z, phase2 ? 65 : 35, 0.0, 0.0, 0.0, phase2 ? 0.25 : 0.2);
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 1.8, z, phase2 ? 120 : 80, phase2 ? 5.0 : 4.0, phase2 ? 5.0 : 4.0, phase2 ? 5.0 : 4.0, 0.2);

            Vec3 center = new Vec3(x, y, z);
            DamageSource src = new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.EXPLOSION), entity);
            for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(phase2 ? 2.5 : 2.0), LivingEntity::isAlive)) {
                if (target != entity) {
                    target.hurt(src, phase2 ? 42.0F : 36.0F);
                    target.addEffect(new MobEffectInstance(TerramityModMobEffects.HEXED.get(), 1, 0));
                }
            }
            serverLevel.explode(null, x, y, z, phase2 ? 7.0F : 6.0F, mode);
        });

        TerramityMod.queueServerWork(80, () -> {
            if (entity.isAlive() && entity instanceof TrialGuardianEntity tg) {
                tg.getEntityData().set(TrialGuardianEntity.DATA_timer, -10);
            }
        });
    }

    private static void playSound(ServerLevel level, BlockPos pos, ResourceLocation id, float vol) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(id);
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.NEUTRAL, vol, 0.9F);
        }
    }
}
