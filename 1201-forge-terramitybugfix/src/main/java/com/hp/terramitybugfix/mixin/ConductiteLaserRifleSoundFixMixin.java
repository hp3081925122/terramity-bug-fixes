package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.ConductiteLaserRifleRightclickedProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 ConductiteLaserRifleRightclickedProcedure 开火同刻重复播放两次 laser 音效的爆音缺陷。
 */
@Mixin(value = ConductiteLaserRifleRightclickedProcedure.class, remap = false)
public abstract class ConductiteLaserRifleSoundFixMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V",
                    ordinal = 2,
                    remap = true
            )
    )
    private static void terramitybugfix$skipDuplicateLaserSound(
            Level level, Player player, BlockPos pos, SoundEvent sound, SoundSource source, float volume, float pitch
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            level.playSound(player, pos, sound, source, volume, pitch);
        }
    }
}
