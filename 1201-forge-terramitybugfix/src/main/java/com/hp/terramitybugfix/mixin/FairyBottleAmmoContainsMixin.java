package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.procedures.FairyBottleReviveProcedure;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复仙灵瓶复活（FairyBottleReviveProcedure）的私有事件重载方法中使用 Inventory#contains 严格比对 NBT 的问题，
 * 避免仙灵瓶带空 {} NBT 时无法触发保命复活。
 */
@Mixin(value = FairyBottleReviveProcedure.class, remap = false)
public abstract class FairyBottleAmmoContainsMixin {
    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Inventory;contains(Lnet/minecraft/world/item/ItemStack;)Z",
                    remap = true
            )
    )
    private static boolean terramitybugfix$matchFairyBottleByItemType(Inventory inventory, ItemStack stack) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixGunAmmoNbtMatching)) {
            return TmBugfixHelpers.inventoryHasItemType(inventory, stack);
        }
        return inventory.contains(stack);
    }
}
