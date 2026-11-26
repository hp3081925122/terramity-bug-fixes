package com.hp.terramitybugfix.mixin.client;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.client.screens.OffhandAmmoDisplayOverlay;
import net.mcreator.terramity.procedures.OffhandAmmoDisplayConditionProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化副手弹药 HUD 覆盖层：副手未持有枪械时直接提前返回，跳过每帧 RenderSystem 状态切换。
 */
@Mixin(value = OffhandAmmoDisplayOverlay.class, remap = false)
public abstract class OffhandAmmoDisplayOverlayOptimizeMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$shortCircuitOffhandAmmoOverlay(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!TmBugfixConfig.getClient(TmBugfixConfig.CLIENT.optimizeHudOverlays)) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !OffhandAmmoDisplayConditionProcedure.execute(player)) {
            ci.cancel();
        }
    }
}
