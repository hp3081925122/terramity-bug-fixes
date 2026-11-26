package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.LifestealProcProcedure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 LifestealProcProcedure：
 * 1. 改用 LivingEntity#heal 避免突破生命上限或复活已死实体；
 * 2. 在服务端通过 ServerLevel#sendParticles 发送吸血粒子，替代服务端空操作的 world.addParticle；
 * 3. 忽略已取消或 0 伤害攻击事件。
 */
@Mixin(value = LifestealProcProcedure.class, remap = false)
public abstract class LifestealFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;D)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$safeLifesteal(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, double amount, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || !(sourceentity instanceof LivingEntity attacker) || world == null || world.isClientSide()) {
            return;
        }
        if (event instanceof LivingAttackEvent attack && (attack.isCanceled() || attack.getAmount() <= 0.0F)) {
            return;
        }
        if (!attacker.isAlive() || !attacker.hasEffect(TerramityModMobEffects.LIFESTEAL.get()) || !attacker.getPersistentData().getBoolean("canHeal")) {
            return;
        }
        int armor = entity instanceof LivingEntity target ? target.getArmorValue() : 0;
        double num = amount * (1.0 - Math.min(20.0, Math.max(armor / 5.0, armor - amount / 2.0)) / 25.0) / 10.0;
        if (num * 1.5 > 2.0) {
            num = 1.3333333333333333;
        }
        float healAmt = (float) (num * 1.5);
        if (healAmt > 0.0F) {
            attacker.heal(healAmt);
        }
        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(TerramityModParticleTypes.LIFESTEAL_PARTICLE.get(), x, y + 1.0, z, 2, 0.15, 0.2, 0.15, 0.05);
        }
        attacker.getPersistentData().putBoolean("canHeal", false);
    }
}
