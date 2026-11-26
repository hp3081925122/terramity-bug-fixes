package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.WarpPipeEntityWalksOnTheBlockProcedure;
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
 * 优化并加固双向跃迁管道（WarpPipeEntityWalksOnTheBlockProcedure）：
 * 1. 先检查服务端与潜行状态再查 BE（消除每 tick 踩踏强制加载目标区块与 18 次重复查询 BE）；
 * 2. 增加 20 tick 防乒乓冷却，防止按住潜行在两端无限往返卡死；
 * 3. 检查目标区块已加载与落点头部空间。
 */
@Mixin(value = WarpPipeEntityWalksOnTheBlockProcedure.class, remap = false)
public abstract class WarpPipeTeleportFixMixin {
    private static final String TAG_COOLDOWN = "tm_warp_pipe_cd";
    private static final ResourceLocation PIPE_SOUND = new ResourceLocation("terramity", "warp_pipe");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeBiDirectionalWarp(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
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
        if (serverLevel.getBlockState(dstPos).getBlock() != serverLevel.getBlockState(srcPos).getBlock()) {
            return;
        }
        BlockEntity dstBe = serverLevel.getBlockEntity(dstPos);
        if (dstBe == null) {
            return;
        }
        CompoundTag dstData = dstBe.getPersistentData();
        if ((int) Math.floor(dstData.getDouble("wx")) != srcPos.getX()
                || (int) Math.floor(dstData.getDouble("wy")) != srcPos.getY()
                || (int) Math.floor(dstData.getDouble("wz")) != srcPos.getZ()) {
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
