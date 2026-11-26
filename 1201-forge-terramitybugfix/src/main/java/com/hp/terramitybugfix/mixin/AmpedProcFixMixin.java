package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.AmpedProcProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 AmpedProcProcedure 同刻双倍重复播放暴击音效的问题，并尊重已取消伤害事件。
 */
@Mixin(value = AmpedProcProcedure.class, remap = false)
public abstract class AmpedProcFixMixin {
    private static final ResourceLocation CRIT_SOUND = new ResourceLocation("minecraft", "entity.player.attack.crit");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;D)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$dedupAmpedSound(
            Event event, LevelAccessor world, double x, double y, double z, Entity sourceentity, double amount, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(sourceentity instanceof LivingEntity attacker) || world == null || world.isClientSide()) {
            return;
        }
        if (event instanceof LivingHurtEvent hurt && (hurt.isCanceled() || hurt.getAmount() <= 0.0F)) {
            return;
        }
        if (attacker.hasEffect(TerramityModMobEffects.AMPED.get())) {
            if (event instanceof LivingHurtEvent hurt) {
                hurt.setAmount((float) (hurt.getAmount() * 1.5));
            }
            TmWave3Helper.playSoundServer(world, x, y, z, CRIT_SOUND, SoundSource.PLAYERS, 1.0F, (float) Mth.nextDouble(RandomSource.create(), 0.9, 1.1));
            if (world instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ENCHANTED_HIT, x, y + 1.0, z, 20, 0.3, 0.5, 0.3, 0.2);
            }
        }
    }
}
