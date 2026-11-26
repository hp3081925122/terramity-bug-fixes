package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmBlockScanOptimizer;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.TrialGuardianDeathTimeIsReachedProcedure;
import net.mcreator.terramity.procedures.TrialGuardianDespawnTwoProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化试炼守卫（Trial Guardian）死亡与消失时的灯方块复原扫描：
 * 用 LevelChunkSection 调色板过滤替换半径 49 球体的 97 万次暴力循环。
 */
@Mixin(value = TrialGuardianDeathTimeIsReachedProcedure.class, remap = false)
public abstract class TrialGuardianDeathScanOptimizeMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$optimizedDeathLampRestore(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        ci.cancel();
        if (world == null) {
            return;
        }
        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SOUL, x, y, z, 75, 1.0, 1.0, 1.0, 0.1);
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 75, 1.0, 1.0, 1.0, 0.1);
            serverLevel.sendParticles(TerramityModParticleTypes.STYGIAN_PARTICLE.get(), x, y, z, 75, 1.0, 1.0, 1.0, 0.1);
        }
        if (!world.isClientSide() && world instanceof Level level) {
            BlockPos pos = BlockPos.containing(x, y, z);
            SoundEvent s1 = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("terramity", "ascendedbottom"));
            if (s1 != null) {
                level.playSound(null, pos, s1, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            SoundEvent s2 = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("minecraft", "block.glass.break"));
            if (s2 != null) {
                level.playSound(null, pos, s2, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
        }
        TmBlockScanOptimizer.replaceBlockInSphereFast(
                world, x, y, z, 49, TerramityModBlocks.OMEN_LAMP.get(), TerramityModBlocks.SOUL_LAMP.get()
        );
    }
}
