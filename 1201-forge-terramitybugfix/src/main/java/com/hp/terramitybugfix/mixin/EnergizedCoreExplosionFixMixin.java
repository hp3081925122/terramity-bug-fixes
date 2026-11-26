package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.EnergizedCoreExplosionProcedure;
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
 * 修复充能核心爆炸（EnergizedCoreExplosionProcedure）：
 * 1. 45 tick 延迟引爆前检查施放实体仍存活且未切换维度；
 * 2. 伤害过滤为 LivingEntity，尊重 ALLOW_TERRAMITY_EXPLOSIVES 与 mobGriefing 游戏规则。
 */
@Mixin(value = EnergizedCoreExplosionProcedure.class, remap = false)
public abstract class EnergizedCoreExplosionFixMixin {
    private static final ResourceLocation SOUND_ALARM = new ResourceLocation("terramity", "trial_guardian_alarm");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeEnergizedCore(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosiveProjectileNullOwner)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_ALARM);
        if (sound != null) {
            serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.NEUTRAL, 3.0F, 0.9F);
        }
        if (entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(TerramityModMobEffects.TREMOR.get(), 45, 0));
        }

        TerramityMod.queueServerWork(45, () -> {
            if (!entity.isAlive() || entity.isRemoved() || entity.level() != serverLevel) {
                return;
            }
            double ex = entity.getX();
            double ey = entity.getY();
            double ez = entity.getZ();
            serverLevel.sendParticles(TerramityModParticleTypes.STYGIAN_PARTICLE.get(), ex, ey + 1.8, ez, 65, 0.0, 0.0, 0.0, 0.25);
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, ex, ey + 1.8, ez, 120, 5.0, 5.0, 5.0, 0.2);

            Level.ExplosionInteraction mode = TmBugfixHelpers.canTerramityExplosiveBreakBlocks(serverLevel)
                    ? Level.ExplosionInteraction.TNT
                    : Level.ExplosionInteraction.NONE;
            serverLevel.explode(null, ex, ey, ez, 12.0F, mode);

            Vec3 center = new Vec3(ex, ey, ez);
            DamageSource src = new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.EXPLOSION), entity);
            for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(2.5), LivingEntity::isAlive)) {
                if (target != entity) {
                    target.hurt(src, 42.0F);
                    target.addEffect(new MobEffectInstance(TerramityModMobEffects.HEXED.get(), 1, 0));
                }
            }
        });
    }
}
