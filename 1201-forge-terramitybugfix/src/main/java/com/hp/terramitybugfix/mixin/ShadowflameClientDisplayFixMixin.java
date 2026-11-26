package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.ShadowflameClientDisplayRandomProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复暗影火客户端随机显示（ShadowflameClientDisplayRandomProcedure）在客户端渲染线程狂塞 TerramityMod.queueServerWork 导致的内存泄漏与并发崩溃：
 * 改为直接在当前帧按同等概率生成客户端粒子与环境音效，彻底消除跨线程入队。
 */
@Mixin(value = ShadowflameClientDisplayRandomProcedure.class, remap = false)
public abstract class ShadowflameClientDisplayFixMixin {
    private static final ResourceLocation FIRE_AMBIENT = new ResourceLocation("minecraft", "block.fire.ambient");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$directClientParticlesNoWorkQueue(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (!world.isClientSide() || !(world instanceof Level level)) {
            return;
        }
        RandomSource rand = level.random;
        if (rand.nextDouble() <= 0.6) {
            level.addParticle(
                    TerramityModParticleTypes.NYXIUM_FLAME.get(),
                    x + Mth.nextDouble(rand, 0.35, 0.65),
                    y + Mth.nextDouble(rand, 0.3, 0.8),
                    z + Mth.nextDouble(rand, 0.35, 0.65),
                    0.0, 0.175, 0.0
            );
        }
        if (rand.nextDouble() <= 0.55) {
            level.addParticle(
                    TerramityModParticleTypes.NYXIUM_FLAME.get(),
                    x + Mth.nextDouble(rand, 0.35, 0.65),
                    y + Mth.nextDouble(rand, 0.3, 0.8),
                    z + Mth.nextDouble(rand, 0.35, 0.65),
                    0.0, 0.175, 0.0
            );
        }
        if (rand.nextDouble() <= 0.5) {
            level.addParticle(
                    ParticleTypes.SMOKE,
                    x + Mth.nextDouble(rand, 0.35, 0.65),
                    y + Mth.nextDouble(rand, 0.3, 0.8),
                    z + Mth.nextDouble(rand, 0.35, 0.65),
                    0.0, 0.175, 0.0
            );
        }
        if (rand.nextDouble() <= 0.025) {
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(FIRE_AMBIENT);
            if (sound != null) {
                level.playLocalSound(x, y, z, sound, SoundSource.NEUTRAL, 0.6F, 1.0F, false);
            }
        }
    }
}
