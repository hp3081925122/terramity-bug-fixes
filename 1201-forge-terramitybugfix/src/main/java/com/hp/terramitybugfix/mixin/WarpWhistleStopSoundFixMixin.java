package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.WarpWhistleOnPlayerStoppedUsingProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 WarpWhistleOnPlayerStoppedUsingProcedure：用原生定向停音包替代全服 /stopsound @a 指令。
 */
@Mixin(value = WarpWhistleOnPlayerStoppedUsingProcedure.class, remap = false)
public abstract class WarpWhistleStopSoundFixMixin {
    private static final ResourceLocation WHISTLE_SOUND = new ResourceLocation("terramity", "warp_whistle_full");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$stopWhistleForCasterOnly(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null) {
            return;
        }
        TmWave3Helper.stopSoundForPlayer(entity, WHISTLE_SOUND);
        if (entity instanceof LivingEntity lv) {
            lv.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            lv.removeEffect(TerramityModMobEffects.WARPING.get());
        }
        if (entity instanceof Player player && itemstack != null) {
            player.getCooldowns().addCooldown(itemstack.getItem(), 200);
        }
    }
}
