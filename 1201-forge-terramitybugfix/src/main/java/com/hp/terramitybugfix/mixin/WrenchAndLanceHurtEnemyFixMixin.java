package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.item.DebugWrenchItem;
import net.mcreator.terramity.item.PlumbersWrenchItem;
import net.mcreator.terramity.item.UnholyLanceItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 DebugWrenchItem、PlumbersWrenchItem 与 UnholyLanceItem 在 hurtEnemy 中将受击目标（entity）误传给 hurtAndBreak 的缺陷：
 * 改为正确传入攻击者（sourceentity），避免把碎裂事件绑定到受害者身上。
 */
@Mixin(value = {
        DebugWrenchItem.class,
        PlumbersWrenchItem.class,
        UnholyLanceItem.class
})
public abstract class WrenchAndLanceHurtEnemyFixMixin {
    @Inject(method = "hurtEnemy", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$damageAttackerWeapon(
            ItemStack itemstack, LivingEntity target, LivingEntity attacker, CallbackInfoReturnable<Boolean> cir
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        int cost = ((Object) this instanceof UnholyLanceItem) ? 1 : 2;
        if (attacker != null) {
            itemstack.hurtAndBreak(cost, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }
        cir.setReturnValue(true);
    }
}
