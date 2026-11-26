package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.world.inventory.BloodContractUIMenu;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复血契界面（BloodContractUIMenu）的 stillValid 恒返回 true 问题：
 * 当玩家丢弃或切换手中血契时，服务端与客户端自动关闭界面。
 */
@Mixin(BloodContractUIMenu.class)
public abstract class BloodContractMenuValidMixin {
    @Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$requireHoldingBloodContractInMenu(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            return;
        }
        if (player == null || !player.isAlive()) {
            cir.setReturnValue(false);
            return;
        }
        boolean holding = player.getMainHandItem().is(TerramityModItems.BLOOD_CONTRACT.get())
                || player.getOffhandItem().is(TerramityModItems.BLOOD_CONTRACT.get());
        cir.setReturnValue(holding);
    }
}
