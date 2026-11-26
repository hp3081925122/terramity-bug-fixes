package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.FragileDivinityProcProcedure;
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
 * 修复 FragileDivinityProcProcedure 直接调用 setHealth(0.0F) 绕过伤害管线的问题：
 * 改为通过 LivingHurtEvent#setAmount 施加致命伤害，确保死亡来源、不死图腾与各类复活饰品按正常管线结算。
 */
@Mixin(value = FragileDivinityProcProcedure.class, remap = false)
public abstract class FragileDivinityFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$lethalEventAmount(Event event, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity lv) || lv.level().isClientSide() || !lv.isAlive()) {
            return;
        }
        if (event instanceof LivingHurtEvent hurt && (hurt.isCanceled() || hurt.getAmount() <= 0.0F)) {
            return;
        }
        if (!CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.FRAGILE_DIVINITY.get(), lv).isPresent()) {
            return;
        }
        if (event instanceof LivingHurtEvent hurt) {
            float lethal = Math.max(hurt.getAmount(), (lv.getMaxHealth() + lv.getAbsorptionAmount()) * 100.0F + 1000.0F);
            hurt.setAmount(lethal);
        } else {
            lv.hurt(lv.damageSources().genericKill(), Float.MAX_VALUE);
        }
    }
}
