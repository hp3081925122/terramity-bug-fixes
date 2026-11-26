package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.SolarSafeguardPendantWhileBaubleIsEquippedTickProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 SolarSafeguardPendantWhileBaubleIsEquippedTickProcedure：
 * 1. 末地虚空弹起时设置 hurtMarked = true 并重置 fallDistance，修复联机不生效问题；
 * 2. 燃烧回血改为每 10 tick 服务端调用 heal(0.5F)（等价半颗心/秒），避免每 tick 写血量与每 tick 发粒子包；
 * 3. 防火效果刷新改为仅在剩余时间 < 20 tick 时补足，减少无意义状态同步。
 */
@Mixin(value = SolarSafeguardPendantWhileBaubleIsEquippedTickProcedure.class, remap = false)
public abstract class SolarSafeguardFixMixin {
    private static final ResourceLocation FIRECHARGE_SOUND = new ResourceLocation("minecraft", "item.firecharge.use");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeSolarSafeguard(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity lv) || !(world instanceof ServerLevel serverLevel) || !lv.isAlive()) {
            return;
        }
        MobEffectInstance existing = lv.getEffect(MobEffects.FIRE_RESISTANCE);
        if (existing == null || existing.getDuration() < 20) {
            lv.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, false, false));
        }
        if (lv.isOnFire() && (lv.tickCount % 10) == 0 && lv.getHealth() > 0.0F) {
            if (lv.getHealth() < lv.getMaxHealth()) {
                lv.heal(0.5F);
            }
            serverLevel.sendParticles(TerramityModParticleTypes.GOLD_GLITTER.get(), x, y + 0.2, z, 2, 0.2, 0.45, 0.2, 0.075);
        }
        if (lv.getY() < 1.0 && serverLevel.dimension() == Level.END) {
            TmWave3Helper.playSoundServer(serverLevel, x, y, z, FIRECHARGE_SOUND, SoundSource.NEUTRAL, 4.0F, 1.0F);
            serverLevel.sendParticles(ParticleTypes.LAVA, x, y, z, 30, 1.0, 0.0, 1.0, 0.05);
            serverLevel.sendParticles(ParticleTypes.FLAME, x, y, z, 30, 1.0, 0.0, 1.0, 0.05);
            Vec3 motion = lv.getDeltaMovement();
            lv.setDeltaMovement(motion.x, 4.0, motion.z);
            lv.hurtMarked = true;
            lv.resetFallDistance();
        }
    }
}
