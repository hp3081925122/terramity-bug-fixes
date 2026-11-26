package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.procedures.BlackWarpPipeTeleportProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化并加固黑色跃迁管道（BlackWarpPipeTeleportProcedure）：先检查服务端与潜行、单次读取 BE、校验目标区块已加载并添加防重复冷却。
 */
@Mixin(value = BlackWarpPipeTeleportProcedure.class, remap = false)
public abstract class BlackWarpPipeTeleportFixMixin {
    private static final String TAG_COOLDOWN = "tm_warp_pipe_cd";
    private static final ResourceLocation PIPE_SOUND = new ResourceLocation("terramity", "warp_pipe");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeBlackWarp(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !entity.isShiftKeyDown() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        long now = serverLevel.getGameTime();
        if (now < entity.getPersistentData().getLong(TAG_COOLDOWN)) {
            return;
        }

        BlockPos srcPos = BlockPos.containing(x, y, z);
        BlockEntity srcBe = serverLevel.getBlockEntity(srcPos);
        if (srcBe == null) {
            return;
        }
        CompoundTag srcData = srcBe.getPersistentData();
        if (!srcData.contains("wx") || !srcData.contains("wy") || !srcData.contains("wz")) {
            return;
        }
        int tx = (int) Math.floor(srcData.getDouble("wx"));
        int ty = (int) Math.floor(srcData.getDouble("wy"));
        int tz = (int) Math.floor(srcData.getDouble("wz"));
        BlockPos dstPos = new BlockPos(tx, ty, tz);
        if (dstPos.equals(srcPos) || !serverLevel.isLoaded(dstPos)) {
            return;
        }
        if (!serverLevel.getBlockState(dstPos).is(TerramityModBlocks.WHITE_WARP_PIPE.get())) {
            return;
        }

        entity.getPersistentData().putLong(TAG_COOLDOWN, now + 20L);
        double destY = serverLevel.getBlockState(dstPos.above(2)).isAir() ? ty + 2.0 : ty + 1.1;
        playWarpSound(serverLevel, srcPos);
        entity.teleportTo(tx + 0.5, destY, tz + 0.5);
        if (entity instanceof ServerPlayer sp) {
            sp.connection.teleport(tx + 0.5, destY, tz + 0.5, sp.getYRot(), sp.getXRot());
        }
        playWarpSound(serverLevel, dstPos);
    }

    private static void playWarpSound(ServerLevel level, BlockPos pos) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(PIPE_SOUND);
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }
}
