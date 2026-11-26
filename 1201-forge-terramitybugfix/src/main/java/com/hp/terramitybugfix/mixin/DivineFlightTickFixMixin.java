package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import com.hp.terramitybugfix.util.TmLocalizationHelper;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.DivineFlightOnEffectActiveTickProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复神圣飞行（DivineFlightOnEffectActiveTickProcedure）：
 * 1. 超过 y > 320 移除效果后立刻 return，根治生存玩家永久白嫖创造飞行漏洞；
 * 2. 通过延迟队列移除药水，消除 LivingEntity#tickEffects 中的 CME；
 * 3. 仅在服务端且 mayfly 从 false 变为 true 时同步能力并打标，彻底消除 20Hz 网络发包风暴并兼容其他飞行模组。
 */
@Mixin(value = DivineFlightOnEffectActiveTickProcedure.class, remap = false)
public abstract class DivineFlightTickFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeDivineFlightTick(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide()) {
            return;
        }
        if (world instanceof ServerLevel serverLevel) {
            RandomSource rng = serverLevel.getRandom();
            if (rng.nextFloat() <= 0.5F) {
                serverLevel.sendParticles(
                        ParticleTypes.WAX_OFF,
                        entity.getX(),
                        entity.getY() + 0.5,
                        entity.getZ(),
                        1,
                        Mth.nextDouble(rng, -0.5, 0.5),
                        Mth.nextDouble(rng, 0.0, 1.5),
                        Mth.nextDouble(rng, -0.5, 0.5),
                        0.05
                );
            }
        }

        if (entity.getY() > 320.0) {
            if (entity instanceof LivingEntity lv) {
                TmEffectFixHelper.deferRemoveEffect(lv, TerramityModMobEffects.DIVINE_FLIGHT.get());
            }
            if (entity instanceof Player player) {
                TmEffectFixHelper.revokeDivineFlightIfGranted(player, true);
                player.displayClientMessage(TmLocalizationHelper.localizeChat("You cannot fly that high!"), true);
            }
            return;
        }

        if (entity instanceof Player player && !player.isCreative() && !player.isSpectator()) {
            if (!player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                player.getPersistentData().putBoolean(TmEffectFixHelper.DF_GRANTED_KEY, true);
                player.onUpdateAbilities();
            }
        }
    }
}
