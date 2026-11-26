package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.PrismaticGauntletProcProcedure;
import net.mcreator.terramity.procedures.PrismaticRingMathProcedure;
import net.minecraft.world.effect.MobEffectInstance;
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
 * 修复 PrismaticGauntletProcProcedure 两处缺陷：
 * 1. 使用 heal(2.0F) 替代直接 setHealth，确保触发治疗事件且不超最大生命值；
 * 2. 冷却缩减计算传入攻击者（sourceentity）而非受击目标（entity）。
 */
@Mixin(value = PrismaticGauntletProcProcedure.class, remap = false)
public abstract class PrismaticGauntletFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$fixGauntletHealAndCooldown(Event event, Entity entity, Entity sourceentity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || !(sourceentity instanceof LivingEntity attacker) || attacker.level().isClientSide() || !attacker.isAlive()) {
            return;
        }
        if (event instanceof LivingHurtEvent hurt && (hurt.isCanceled() || hurt.getAmount() <= 0.0F)) {
            return;
        }
        if (CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.PRISMATIC_GAUNTLET.get(), attacker).isPresent()
                && !attacker.hasEffect(TerramityModMobEffects.ABILITY_COOLDOWN.get())) {
            attacker.heal(2.0F);
            int cd = Math.max(1, (int) (100.0 * PrismaticRingMathProcedure.execute(attacker)));
            attacker.addEffect(new MobEffectInstance(TerramityModMobEffects.ABILITY_COOLDOWN.get(), cd, 0));
        }
    }
}
