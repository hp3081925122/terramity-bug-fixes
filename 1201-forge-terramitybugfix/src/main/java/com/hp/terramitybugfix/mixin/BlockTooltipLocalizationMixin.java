package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmLocalizationHelper;
import net.mcreator.terramity.block.CthonianVoidBlock;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 将冥渊虚空方块（CthonianVoidBlock）硬编码英文 Tooltip 转为可翻译键组件。
 */
@Mixin(CthonianVoidBlock.class)
public abstract class BlockTooltipLocalizationMixin {
    @Redirect(
            method = "appendHoverText",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"
            )
    )
    private MutableComponent terramitybugfix$localizeBlockTooltip(String text) {
        return TmLocalizationHelper.localizeTooltip(text);
    }
}
