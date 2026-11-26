package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.network.BloodContractUIButtonMessage;
import net.mcreator.terramity.network.OcarinaOfPowerUIButtonMessage;
import net.mcreator.terramity.world.inventory.BloodContractUIMenu;
import net.mcreator.terramity.world.inventory.OcarinaOfPowerUIMenu;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 加固血契与力量陶笛的 2 个 UI 按钮 C2S 网络包：
 * 校验发送者存活、非旁观、确实打开了对应容器菜单并持有对应物品，防止伪造发包越权远程签名或篡改任意物品 NBT。
 */
@Mixin(value = {
        BloodContractUIButtonMessage.class,
        OcarinaOfPowerUIButtonMessage.class
}, remap = false)
public abstract class UiButtonPacketGuardMixin {
    @Inject(method = "handleButtonAction", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$guardUiButtonAction(Player entity, int buttonID, int x, int y, int z, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            return;
        }
        if (entity == null || !entity.isAlive() || entity.isRemoved() || entity.isSpectator()) {
            ci.cancel();
            return;
        }
        boolean inBloodMenu = entity.containerMenu instanceof BloodContractUIMenu;
        boolean inOcarinaMenu = entity.containerMenu instanceof OcarinaOfPowerUIMenu;
        if (!inBloodMenu && !inOcarinaMenu) {
            ci.cancel();
            return;
        }
        if (inBloodMenu) {
            boolean holdingContract = entity.getMainHandItem().is(TerramityModItems.BLOOD_CONTRACT.get())
                    || entity.getOffhandItem().is(TerramityModItems.BLOOD_CONTRACT.get());
            if (!holdingContract || buttonID != 0) {
                ci.cancel();
            }
        } else {
            boolean holdingOcarina = entity.getMainHandItem().is(TerramityModItems.OCARINA_OF_POWER.get())
                    || entity.getOffhandItem().is(TerramityModItems.OCARINA_OF_POWER.get());
            if (!holdingOcarina || buttonID < 0 || buttonID > 4) {
                ci.cancel();
            }
        }
    }
}
