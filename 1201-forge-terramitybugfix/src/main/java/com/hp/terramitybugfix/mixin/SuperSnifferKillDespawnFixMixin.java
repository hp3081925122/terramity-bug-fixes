package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.configuration.TerramityBossHealthConfigConfiguration;
import net.mcreator.terramity.procedures.SuperSnifferThisEntityKillsAnotherOneProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 SuperSnifferThisEntityKillsAnotherOneProcedure 多人联机击杀一名玩家即强制 Boss 消失的问题。
 */
@Mixin(value = SuperSnifferThisEntityKillsAnotherOneProcedure.class, remap = false)
public abstract class SuperSnifferKillDespawnFixMixin {
    private static final ResourceLocation KILL_SOUND = new ResourceLocation("terramity", "super_sniffer_kill");
    private static final ResourceLocation WARP_SOUND = new ResourceLocation("terramity", "super_sniffer_warp");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$multiplayerSafeSnifferKill(
            LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (entity == null || sourceentity == null || world == null || world.isClientSide()) {
            return;
        }
        TmWave3Helper.playSoundServer(world, x, y, z, KILL_SOUND, SoundSource.NEUTRAL, 6.0F, 1.0F);
        if (Boolean.TRUE.equals(TerramityBossHealthConfigConfiguration.BOSS_DESPAWN.get()) && entity instanceof Player) {
            TerramityMod.queueServerWork(20, () -> {
                if (!sourceentity.isAlive() || sourceentity.isRemoved()) {
                    return;
                }
                if (TmWave3Helper.hasOtherAliveCombatPlayerNearby(world, sourceentity.position(), 48.0, entity)) {
                    return;
                }
                TmWave3Helper.playSoundServer(world, sourceentity.getX(), sourceentity.getY(), sourceentity.getZ(), WARP_SOUND, SoundSource.NEUTRAL, 6.0F, 1.0F);
                if (world instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, sourceentity.getX(), sourceentity.getY() + 1.0, sourceentity.getZ(), 4, 1.0, 1.0, 1.0, Mth.nextDouble(RandomSource.create(), 0.15, 0.3));
                }
                sourceentity.discard();
            });
        }
    }
}
