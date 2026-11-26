package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.AnvilTalismanProcProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 修复 AnvilTalismanProcProcedure 站立误触发问题：
 * 玩家站立时重力速度常为 -0.0784，原代码判定 deltaMovement.y < 0 会导致站在平地上每次攻击都错误增伤。
 * 改为仅在真正空中下落（!onGround() 且 fallDistance > 1.5F）时触发，并对增伤倍率设置合理上限。
 */
@Mixin(value = AnvilTalismanProcProcedure.class, remap = false)
public abstract class AnvilTalismanFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;D)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$trueFallingBonus(Event event, Entity sourceentity, double amount, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(sourceentity instanceof LivingEntity lv) || !(event instanceof LivingHurtEvent hurt)) {
            return;
        }
        if (hurt.isCanceled() || hurt.getAmount() <= 0.0F) {
            return;
        }
        if (!lv.onGround() && lv.fallDistance > 1.5F
                && CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.ANVIL_TALISMAN.get(), lv).isPresent()) {
            double bonus = Math.min(2.0, Math.max(Math.abs(lv.getDeltaMovement().y) * 0.5, lv.fallDistance * 0.125));
            hurt.setAmount((float) (hurt.getAmount() * (1.0 + bonus)));
        }
    }
}
