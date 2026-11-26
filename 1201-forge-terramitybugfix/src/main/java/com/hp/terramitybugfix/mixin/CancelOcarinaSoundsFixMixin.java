package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.procedures.CancelOcarinaSoundsProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 CancelOcarinaSoundsProcedure：
 * 将全局指令 /stopsound @a * terramity:... 替换为向周围 32 格玩家发送原生 ClientboundStopSoundPacket，避免打断全服其他玩家音乐并消除命令解析开销。
 */
@Mixin(value = CancelOcarinaSoundsProcedure.class, remap = false)
public abstract class CancelOcarinaSoundsFixMixin {
    private static final ResourceLocation[] SONGS = {
            null,
            new ResourceLocation("terramity", "prelude_to_battle"),
            new ResourceLocation("terramity", "song_of_amplitude"),
            new ResourceLocation("terramity", "symphony_of_storms"),
            new ResourceLocation("terramity", "requiem_of_light"),
            new ResourceLocation("terramity", "elegy_of_the_night")
    };

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$localStopOcarinaSound(
            LevelAccessor world, double x, double y, double z, ItemStack itemstack, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || itemstack == null) {
            return;
        }
        int songId = (int) Math.round(TmBugfixHelpers.getTagReadOnly(itemstack).getDouble("songID"));
        if (songId >= 1 && songId < SONGS.length) {
            TmWave3Helper.stopSoundForNearbyPlayers(world, x, y, z, 32.0, SONGS[songId]);
        }
    }
}
