package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.ShadowflameBlockDestroyedByPlayerProcedure;
import net.mcreator.terramity.procedures.ShadowflamePlayerStartsToDestroyProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复暗影火扑灭过程写反 world.isClientSide() 导致多人联机无法向周围玩家播放熄灭音效的问题。
 */
@Mixin(value = {ShadowflameBlockDestroyedByPlayerProcedure.class, ShadowflamePlayerStartsToDestroyProcedure.class}, remap = false)
public abstract class ShadowflameDestroySoundFixMixin {
    private static final ResourceLocation SOUND_EXTINGUISH = new ResourceLocation("minecraft", "block.fire.extinguish");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$playExtinguishOnServer(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!serverLevel.getBlockState(pos).isAir()) {
            serverLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            serverLevel.sendParticles(ParticleTypes.SMOKE, x + 0.5, y + 0.5, z + 0.5, 5, 0.0, 0.5, 0.0, 0.0);
        }
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_EXTINGUISH);
        if (sound != null) {
            serverLevel.playSound(null, pos, sound, SoundSource.BLOCKS, 0.15F, 1.0F);
        }
    }
}
