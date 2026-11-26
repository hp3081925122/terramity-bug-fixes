package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.DivergencyProcProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 DivergencyProcProcedure 共享 NBT 串伤与跨维度/死亡后鞭尸问题：
 * 用本次命中的局部 final 伤害值替代写入攻击者 persistentData("damageNumber")，并在 20 tick 后校验目标仍存活且在同一维度。
 */
@Mixin(value = DivergencyProcProcedure.class, remap = false)
public abstract class DivergencyFixMixin {
    private static final ResourceLocation DIVERGENT_TYPE = new ResourceLocation("terramity", "divergent");
    private static final ResourceLocation EXPLODE_SOUND = new ResourceLocation("minecraft", "entity.generic.explode");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;D)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$isolatedDelayedDivergency(
            Event event, LevelAccessor world, DamageSource damagesource, Entity entity, Entity sourceentity, double amount, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (damagesource == null || entity == null || sourceentity == null || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (event instanceof LivingHurtEvent hurt && (hurt.isCanceled() || hurt.getAmount() <= 0.0F)) {
            return;
        }
        ResourceKey<net.minecraft.world.damagesource.DamageType> divergentKey = ResourceKey.create(Registries.DAMAGE_TYPE, DIVERGENT_TYPE);
        if (damagesource.is(divergentKey)) {
            return;
        }
        if (!(sourceentity instanceof LivingEntity attacker) || !attacker.hasEffect(TerramityModMobEffects.DIVERGENCY.get())) {
            return;
        }
        final float delayedDamage = (float) Math.min(Math.max(0.0, amount), 20.0);
        if (delayedDamage <= 0.0F) {
            return;
        }
        final ResourceKey<Level> originDim = serverLevel.dimension();
        TerramityMod.queueServerWork(20, () -> {
            if (!entity.isAlive() || entity.isRemoved() || !(entity instanceof LivingEntity target) || target.getHealth() <= 0.0F) {
                return;
            }
            if (!entity.level().dimension().equals(originDim)) {
                return;
            }
            entity.invulnerableTime = 0;
            entity.hurt(new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(divergentKey), sourceentity), delayedDamage);
            serverLevel.sendParticles(ParticleTypes.GLOW, entity.getX(), entity.getY(), entity.getZ(), 8, 0.0, 0.0, 0.0, 0.1);
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, entity.getX(), entity.getY(), entity.getZ(), 8, 0.0, 0.0, 0.0, 0.1);
            TmWave3Helper.playSoundServer(serverLevel, entity.getX(), entity.getY(), entity.getZ(), EXPLODE_SOUND, SoundSource.NEUTRAL, 1.0F, 1.0F);
        });
    }
}
