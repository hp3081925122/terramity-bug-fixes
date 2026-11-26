package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.procedures.EnderswapProcProcedure;
import net.mcreator.terramity.procedures.EnderswapProjectileProjectileHitsLivingEntityProcedure;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 EnderswapProjectileProjectileHitsLivingEntityProcedure 三处缺陷：
 * 1. 原代码错误检查发射者（sourceentity）而非目标（entity）的最大生命值 < 100，导致 Boss 可被随意换位入虚空/岩浆；
 * 2. 排除 #forge:bosses 标签实体；
 * 3. 修复第二段传送音效坐标误用 entity.getZ() 的拼写错误。
 */
@Mixin(value = EnderswapProjectileProjectileHitsLivingEntityProcedure.class, remap = false)
public abstract class EnderswapHitFixMixin {
    private static final TagKey<EntityType<?>> BOSSES_TAG = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("forge", "bosses"));
    private static final ResourceLocation TELEPORT_SOUND = new ResourceLocation("minecraft", "entity.enderman.teleport");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$fixEnderswapTargetCheck(
            LevelAccessor world, Entity entity, Entity immediatesourceentity, Entity sourceentity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity target) || immediatesourceentity == null || sourceentity == null || world == null || world.isClientSide()) {
            return;
        }
        if (!target.isAlive() || !sourceentity.isAlive() || !target.level().dimension().equals(sourceentity.level().dimension())) {
            return;
        }
        if (target.getMaxHealth() >= 100.0F || target.getType().is(BOSSES_TAG)) {
            return;
        }
        immediatesourceentity.discard();

        double targetX = target.getX();
        double targetY = target.getY();
        double targetZ = target.getZ();
        double shooterX = sourceentity.getX();
        double shooterY = sourceentity.getY();
        double shooterZ = sourceentity.getZ();

        target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12, 0, false, false));
        if (sourceentity instanceof LivingEntity shooterLiving) {
            shooterLiving.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12, 0, false, false));
        }

        sourceentity.teleportTo(targetX, targetY, targetZ);
        if (sourceentity instanceof ServerPlayer sp) {
            sp.connection.teleport(targetX, targetY, targetZ, sourceentity.getYRot(), sourceentity.getXRot());
        }
        sourceentity.resetFallDistance();
        sourceentity.hurtMarked = true;

        target.teleportTo(shooterX, shooterY, shooterZ);
        if (target instanceof ServerPlayer sp) {
            sp.connection.teleport(shooterX, shooterY, shooterZ, target.getYRot(), target.getXRot());
        }
        target.resetFallDistance();
        target.hurtMarked = true;

        TmWave3Helper.playSoundServer(world, target.getX(), target.getY(), target.getZ(), TELEPORT_SOUND, SoundSource.NEUTRAL, 1.0F, 1.0F);
        TmWave3Helper.playSoundServer(world, sourceentity.getX(), sourceentity.getY(), sourceentity.getZ(), TELEPORT_SOUND, SoundSource.NEUTRAL, 1.0F, 1.0F);

        TerramityMod.queueServerWork(100, () -> EnderswapProcProcedure.execute(world, target, sourceentity));
    }
}
