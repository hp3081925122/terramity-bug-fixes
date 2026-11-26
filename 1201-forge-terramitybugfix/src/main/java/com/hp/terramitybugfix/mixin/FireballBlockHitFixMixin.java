package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.procedures.FireballProjectileProjectileHitsBlockProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 FireballProjectileProjectileHitsBlockProcedure 误点燃发射者问题：
 * 方块/入水命中回调中的 entity 参数为发射者本身，原代码调用 entity.setSecondsOnFire(4) 会导致火球碰水或撞墙反烧施法者。
 */
@Mixin(value = FireballProjectileProjectileHitsBlockProcedure.class, remap = false)
public abstract class FireballBlockHitFixMixin {
    private static final ResourceLocation LAVA_POP = new ResourceLocation("minecraft", "block.lava.pop");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$dontIgniteCaster(
            LevelAccessor world, double x, double y, double z, Entity entity, Entity immediatesourceentity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (immediatesourceentity == null || world == null) {
            return;
        }
        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.FLAME, x, y, z, 25, 0.0, 0.0, 0.0, 0.05);
        }
        TmWave3Helper.playSoundServer(world, x, y, z, LAVA_POP, SoundSource.HOSTILE, 2.0F, 1.0F);
        if (!immediatesourceentity.level().isClientSide()) {
            immediatesourceentity.discard();
        }
    }
}
