package com.hp.terramitybugfix.mixin.client;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModKeyMappings;
import net.minecraft.client.Minecraft;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 TerramityModKeyMappings.KeyEventListener.onClientTick 未判断 TickEvent.Phase.END 导致每 tick 双跑的问题。
 */
@Mixin(value = TerramityModKeyMappings.KeyEventListener.class, remap = false)
public abstract class KeyMappingsTickPhaseMixin {
    @Inject(method = "onClientTick", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$requireEndPhaseAndPlayer(TickEvent.ClientTickEvent event, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            return;
        }
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().player == null) {
            ci.cancel();
        }
    }
}
