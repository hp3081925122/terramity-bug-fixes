package com.hp.terramitybugfix.mixin.client;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 TerramityModKeyMappings 全部 7 个按键匿名类在主菜单/断线/重载触发 releaseAll() 时，
 * 未判空 Minecraft.player 与 connection 就直接发包并调用 pressAction(null, ...) 造成的客户端 NPE 崩溃。
 */
@Mixin(targets = {
        "net.mcreator.terramity.init.TerramityModKeyMappings$1",
        "net.mcreator.terramity.init.TerramityModKeyMappings$2",
        "net.mcreator.terramity.init.TerramityModKeyMappings$3",
        "net.mcreator.terramity.init.TerramityModKeyMappings$4",
        "net.mcreator.terramity.init.TerramityModKeyMappings$5",
        "net.mcreator.terramity.init.TerramityModKeyMappings$6",
        "net.mcreator.terramity.init.TerramityModKeyMappings$7"
})
public abstract class KeyMappingsSafeMixin extends KeyMapping {
    protected KeyMappingsSafeMixin(String name, int keyCode, String category) {
        super(name, keyCode, category);
    }

    @Inject(method = "setDown", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$guardNullPlayerOnSetDown(boolean isDown, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.getConnection() == null) {
            super.setDown(isDown);
            ci.cancel();
        }
    }
}
