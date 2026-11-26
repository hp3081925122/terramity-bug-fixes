package com.hp.terramitybugfix.mixin.client;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.client.screens.ScouterOverlayOverlay;
import net.mcreator.terramity.procedures.ScouterOverlayDisplayOverlayIngameProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化侦测器 HUD 覆盖层：未佩戴侦测头盔时直接短路返回，跳过每帧 RenderSystem 状态切换。
 */
@Mixin(value = ScouterOverlayOverlay.class, remap = false)
public abstract class ScouterOverlayOptimizeMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$shortCircuitScouterOverlay(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!TmBugfixConfig.getClient(TmBugfixConfig.CLIENT.optimizeHudOverlays)) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !ScouterOverlayDisplayOverlayIngameProcedure.execute(player)) {
            ci.cancel();
        }
    }
}
