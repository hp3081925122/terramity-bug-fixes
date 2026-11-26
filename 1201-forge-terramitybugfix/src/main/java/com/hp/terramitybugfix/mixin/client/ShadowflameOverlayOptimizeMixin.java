package com.hp.terramitybugfix.mixin.client;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.client.screens.ShadowflameOverlayOverlay;
import net.mcreator.terramity.procedures.ShadowflameOverlayDisplayOverlayIngameProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化暗影之火 HUD 覆盖层：未触发暗影火界面效果时直接短路返回，跳过每帧 RenderSystem 状态切换。
 */
@Mixin(value = ShadowflameOverlayOverlay.class, remap = false)
public abstract class ShadowflameOverlayOptimizeMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$shortCircuitShadowflameOverlay(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!TmBugfixConfig.getClient(TmBugfixConfig.CLIENT.optimizeHudOverlays)) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !ShadowflameOverlayDisplayOverlayIngameProcedure.execute(player.level(), player)) {
            ci.cancel();
        }
    }
}
