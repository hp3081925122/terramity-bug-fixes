package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmLocalizationHelper;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 将血之契约、力量陶笛、弹药袋与纸板箱打开界面时的硬编码菜单标题转为可翻译文本。
 */
@Mixin(targets = {
        "net.mcreator.terramity.item.BloodContractItem$1",
        "net.mcreator.terramity.item.OcarinaOfPowerItem$1",
        "net.mcreator.terramity.item.AmmoBagItem$1",
        "net.mcreator.terramity.block.CardboardBoxBlock$1",
        "net.mcreator.terramity.block.CardboardBoxMarkedBlock$1",
        "net.mcreator.terramity.procedures.BloodContractRightclickedProcedure$1"
})
public abstract class ItemMenuDisplayNameLocalizationMixin {
    @Redirect(
            method = "getDisplayName",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"
            )
    )
    private MutableComponent terramitybugfix$localizeMenuTitle(String text) {
        return TmLocalizationHelper.localizeTooltip(text);
    }
}
