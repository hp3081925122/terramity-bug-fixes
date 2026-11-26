package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.procedures.ChronoseraphClockRightclickedProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 ChronoseraphClockRightclickedProcedure 两处严重缺陷：
 * 1. 原代码直接比较总 tick 数 13200L < dayTime < 24000L，导致第 1 天之后永远只把时间倒退回 13200（永远无法调回白天且破坏世界天数与区域难度）；
 *    现改为按 dayTime % 24000L 向前推进至下一个清晨或黄昏，绝不倒拨世界总天数；
 * 2. 仅在服务端扣除经验并本地化广播提示。
 */
@Mixin(value = ChronoseraphClockRightclickedProcedure.class, remap = false)
public abstract class ChronoseraphClockFixMixin {
    private static final ResourceLocation SHIFT_SOUND = new ResourceLocation("minecraft", "entity.glow_squid.death");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$forwardModuloDayTime(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof Player player) || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean creative = player.getAbilities().instabuild;
        if (player.experienceLevel < 15 && !creative) {
            return;
        }
        if (!creative) {
            player.giveExperienceLevels(-15);
        }
        long currentDayTime = serverLevel.getDayTime();
        long timeOfDay = Math.floorMod(currentDayTime, 24000L);
        long targetDayTime;
        if (timeOfDay > 13200L) {
            // 当前处于夜晚 -> 向前推进至次日清晨（余数 0）
            targetDayTime = currentDayTime + (24000L - timeOfDay);
        } else {
            // 当前处于白天 -> 向前推进至当日黄昏（余数 13200）
            targetDayTime = currentDayTime + (13200L - timeOfDay);
        }
        serverLevel.setDayTime(targetDayTime);
        TmWave3Helper.playSoundServer(serverLevel, x, y, z, SHIFT_SOUND, SoundSource.PLAYERS, 2.0F, 1.0F);
        serverLevel.sendParticles(ParticleTypes.CLOUD, x, y + 1.0, z, 50, 0.0, 0.0, 0.0, Mth.nextDouble(RandomSource.create(), 0.1, 0.35));
        if (serverLevel.getServer() != null) {
            Component msg = TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixLocalization)
                    ? Component.translatable("message.terramitybugfix.time_shifted")
                    : Component.literal("Time has been shifted...");
            serverLevel.getServer().getPlayerList().broadcastSystemMessage(msg, false);
        }
        if (itemstack != null) {
            player.getCooldowns().addCooldown(itemstack.getItem(), 20);
        }
    }
}
