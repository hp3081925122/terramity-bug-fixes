package com.hp.terramitybugfix.mixin.client;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.client.screens.AmmoDisplayOverlay;
import net.mcreator.terramity.procedures.AmmoDisplayConditionProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化主手弹药 HUD 覆盖层：未手持枪械时直接提前返回，避免每帧无意义切换 11 次 RenderSystem 状态。
 */
@Mixin(value = AmmoDisplayOverlay.class, remap = false)
public abstract class AmmoDisplayOverlayOptimizeMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$shortCircuitAmmoOverlay(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!TmBugfixConfig.getClient(TmBugfixConfig.CLIENT.optimizeHudOverlays)) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !AmmoDisplayConditionProcedure.execute(player)) {
            ci.cancel();
        }
    }
}
