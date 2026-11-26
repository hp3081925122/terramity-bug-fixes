package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.XPRemedyRingBonusProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 修复 XPRemedyRingBonusProcedure 使用 setHealth 绕过治疗事件与死亡判断的问题，改为服务端安全调用 heal(1.0F)。
 */
@Mixin(value = XPRemedyRingBonusProcedure.class, remap = false)
public abstract class XpRemedyFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$safeXpHeal(Event event, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity instanceof LivingEntity lv && !lv.level().isClientSide() && lv.isAlive()
                && CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.XP_REMEDY_RING.get(), lv).isPresent()) {
            lv.heal(1.0F);
        }
    }
}
