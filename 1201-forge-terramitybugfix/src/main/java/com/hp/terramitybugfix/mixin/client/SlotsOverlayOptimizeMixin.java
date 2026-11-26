package com.hp.terramitybugfix.mixin.client;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.client.screens.SlotsOverlayOverlay;
import net.mcreator.terramity.procedures.SlotsOverlayConditionProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化命运眷顾老虎机 HUD 覆盖层：未手持命运眷顾时直接短路返回，跳过每帧 RenderSystem 状态切换。
 */
@Mixin(value = SlotsOverlayOverlay.class, remap = false)
public abstract class SlotsOverlayOptimizeMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$shortCircuitSlotsOverlay(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!TmBugfixConfig.getClient(TmBugfixConfig.CLIENT.optimizeHudOverlays)) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !SlotsOverlayConditionProcedure.execute(player)) {
            ci.cancel();
        }
    }
}
