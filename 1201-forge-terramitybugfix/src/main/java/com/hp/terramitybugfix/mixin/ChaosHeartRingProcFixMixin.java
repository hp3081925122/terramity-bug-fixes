package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.ChaosHeartRingProcProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 修复 ChaosHeartRingProcProcedure 600 tick 旧任务覆盖新目标的问题：
 * 改用过期游戏刻时间戳（chaosHeartExpireTick）替代 600 tick 延时清空任务，避免连续攻击时旧回调误清最新目标。
 */
@Mixin(value = ChaosHeartRingProcProcedure.class, remap = false)
public abstract class ChaosHeartRingProcFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$timestampChaosHeartTarget(
            Event event, LevelAccessor world, Entity entity, Entity sourceentity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity) || !(sourceentity instanceof LivingEntity attacker) || !(world instanceof Level level) || level.isClientSide()) {
            return;
        }
        if (event instanceof LivingHurtEvent hurt && (hurt.isCanceled() || hurt.getAmount() <= 0.0F)) {
            return;
        }
        if (CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.CHAOS_HEART_RING.get(), attacker).isPresent()) {
            attacker.getPersistentData().putString("chaosHeartEntity", entity.getStringUUID());
            attacker.getPersistentData().putLong("chaosHeartExpireTick", level.getGameTime() + 600L);
        }
    }
}
