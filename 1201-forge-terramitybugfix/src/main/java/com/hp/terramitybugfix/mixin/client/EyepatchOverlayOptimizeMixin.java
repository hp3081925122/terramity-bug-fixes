package com.hp.terramitybugfix.mixin.client;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.client.screens.EyepatchOverlayOverlay;
import net.mcreator.terramity.procedures.EyepatchOverlayConditionProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化海盗眼罩 HUD 覆盖层：未佩戴眼罩时直接短路返回，跳过每帧 RenderSystem 状态切换。
 */
@Mixin(value = EyepatchOverlayOverlay.class, remap = false)
public abstract class EyepatchOverlayOptimizeMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$shortCircuitEyepatchOverlay(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!TmBugfixConfig.getClient(TmBugfixConfig.CLIENT.optimizeHudOverlays)) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !EyepatchOverlayConditionProcedure.execute(player)) {
            ci.cancel();
        }
    }
}
