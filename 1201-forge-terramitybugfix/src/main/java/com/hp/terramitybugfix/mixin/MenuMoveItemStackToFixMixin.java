package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.world.inventory.AmmoBagUIMenu;
import net.mcreator.terramity.world.inventory.CardboardBoxStorageMenu;
import net.mcreator.terramity.world.inventory.OcarinaOfPowerUIMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 3 个 MCreator 容器菜单（AmmoBagUIMenu、CardboardBoxStorageMenu、OcarinaOfPowerUIMenu）在 moveItemStackTo
 * 堆叠合并分支中误将槽内现有栈传给 Slot#mayPlace 的模板缺陷（MCR-61）：
 * 将第 0 处 mayPlace 校验参数修正为待移入的 incomingStack，避免空槽无效触发及校验错栈。
 */
@Mixin(value = {
        AmmoBagUIMenu.class,
        CardboardBoxStorageMenu.class,
        OcarinaOfPowerUIMenu.class
})
public abstract class MenuMoveItemStackToFixMixin {
    @Redirect(
            method = "moveItemStackTo(Lnet/minecraft/world/item/ItemStack;IIZ)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/inventory/Slot;mayPlace(Lnet/minecraft/world/item/ItemStack;)Z",
                    ordinal = 0
            )
    )
    private boolean terramitybugfix$checkIncomingStackMayPlace(
            Slot slot,
            ItemStack existingStack,
            ItemStack incomingStack,
            int startIndex,
            int endIndex,
            boolean reverseDirection
    ) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            return slot.mayPlace(incomingStack);
        }
        return slot.mayPlace(existingStack);
    }
}
