package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmLocalizationHelper;
import net.mcreator.terramity.procedures.GreenPipeProcProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复绿色/彩色跃迁管道绑定过程（GreenPipeProcProcedure）的大括号错位缺陷：
 * 距离 >= 64 格时必须中止绑定而非继续写入坐标，且阻止同坐标自绑定与跨维度/未加载误绑定。
 */
@Mixin(value = GreenPipeProcProcedure.class, remap = false)
public abstract class GreenPipeProcFixMixin {
    private static final String TAG_BOUND_FLAG = "tm_pipe_bound";
    private static final ResourceLocation BELL_SOUND = new ResourceLocation("minecraft", "block.note_block.bell");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$fixDistanceBraceAndBind(LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || itemstack == null || itemstack.isEmpty() || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        BlockPos curPos = BlockPos.containing(x, y, z);
        if (entity.isShiftKeyDown()) {
            playBell(serverLevel, curPos);
            CompoundTag tag = itemstack.getOrCreateTag();
            tag.putDouble("bindx", curPos.getX());
            tag.putDouble("bindy", curPos.getY());
            tag.putDouble("bindz", curPos.getZ());
            tag.putBoolean("tm_has_bind", true);
            if (entity instanceof Player player) {
                Component msg = TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixLocalization)
                        ? Component.translatable("message.terramitybugfix.wrench_bound", curPos.getX(), curPos.getY(), curPos.getZ())
                        : Component.literal("Wrench bound to x=" + curPos.getX() + ", y=" + curPos.getY() + ", z=" + curPos.getZ());
                player.displayClientMessage(msg, true);
            }
            return;
        }

        CompoundTag tag = itemstack.getTag();
        if (tag == null) {
            return;
        }
        double bx = tag.getDouble("bindx");
        double by = tag.getDouble("bindy");
        double bz = tag.getDouble("bindz");
        boolean hasBind = tag.getBoolean("tm_has_bind") || bx != 0.0 || by != 0.0 || bz != 0.0;
        if (!hasBind) {
            return;
        }

        BlockPos targetPos = BlockPos.containing(bx, by, bz);
        if (targetPos.equals(curPos) || !serverLevel.isLoaded(targetPos)) {
            return;
        }
        if (serverLevel.getBlockState(targetPos).getBlock() != serverLevel.getBlockState(curPos).getBlock()) {
            return;
        }

        double distSq = curPos.distSqr(targetPos);
        if (distSq >= 64.0 * 64.0) {
            if (entity instanceof Player player) {
                player.displayClientMessage(TmLocalizationHelper.localizeChat("Pipes too far apart"), true);
            }
            // 原版此处大括号错位导致超距后仍继续写入并完成跨图传送绑定，此处正确中止
            return;
        }

        playBell(serverLevel, curPos);

        BlockEntity curBe = serverLevel.getBlockEntity(curPos);
        BlockEntity targetBe = serverLevel.getBlockEntity(targetPos);
        if (curBe != null) {
            CompoundTag data = curBe.getPersistentData();
            data.putDouble("wx", targetPos.getX());
            data.putDouble("wy", targetPos.getY());
            data.putDouble("wz", targetPos.getZ());
            data.putBoolean(TAG_BOUND_FLAG, true);
            curBe.setChanged();
            BlockState bs = serverLevel.getBlockState(curPos);
            serverLevel.sendBlockUpdated(curPos, bs, bs, 3);
        }
        if (targetBe != null) {
            CompoundTag data = targetBe.getPersistentData();
            data.putDouble("wx", curPos.getX());
            data.putDouble("wy", curPos.getY());
            data.putDouble("wz", curPos.getZ());
            data.putBoolean(TAG_BOUND_FLAG, true);
            targetBe.setChanged();
            BlockState bs = serverLevel.getBlockState(targetPos);
            serverLevel.sendBlockUpdated(targetPos, bs, bs, 3);
        }

        if (entity instanceof Player player) {
            Component msg = TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixLocalization)
                    ? Component.translatable("message.terramitybugfix.pipe_bound", targetPos.getX(), targetPos.getY(), targetPos.getZ())
                    : Component.literal("Pipe bound to x=" + targetPos.getX() + ", y=" + targetPos.getY() + ", z=" + targetPos.getZ());
            player.displayClientMessage(msg, true);
        }

        tag.putDouble("bindx", 0.0);
        tag.putDouble("bindy", 0.0);
        tag.putDouble("bindz", 0.0);
        tag.putBoolean("tm_has_bind", false);
    }

    private static void playBell(ServerLevel level, BlockPos pos) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(BELL_SOUND);
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }
}
