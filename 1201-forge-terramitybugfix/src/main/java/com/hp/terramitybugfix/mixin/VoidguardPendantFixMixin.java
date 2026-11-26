package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.procedures.VoidguardPendantWhileEquippedProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 VoidguardPendantWhileEquippedProcedure：末地虚空救援弹射时补充 hurtMarked = true 与 resetFallDistance()，修复联机失效问题。
 */
@Mixin(value = VoidguardPendantWhileEquippedProcedure.class, remap = false)
public abstract class VoidguardPendantFixMixin {
    private static final ResourceLocation GALEBOUNCE = new ResourceLocation("terramity", "galebounce");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$syncVoidguardLaunch(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || !(world instanceof ServerLevel serverLevel) || !entity.isAlive()) {
            return;
        }
        if (entity.getY() < 1.0 && serverLevel.dimension() == Level.END) {
            TmWave3Helper.playSoundServer(serverLevel, x, y, z, GALEBOUNCE, SoundSource.NEUTRAL, 1.0F, 1.0F);
            serverLevel.sendParticles(ParticleTypes.CLOUD, x, y, z, 20, 1.5, 0.0, 1.5, 0.05);
            Vec3 motion = entity.getDeltaMovement();
            entity.setDeltaMovement(motion.x, 4.0, motion.z);
            entity.hurtMarked = true;
            entity.resetFallDistance();
        }
    }
}
