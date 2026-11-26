package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.CartonOfGlowberryMilkWhileBaubleIsEquippedTickProcedure;
import net.mcreator.terramity.procedures.CartonOfMilkWhileBaubleIsEquippedTickProcedure;
import net.mcreator.terramity.procedures.EyeglassesWhileBaubleIsEquippedTickProcedure;
import net.mcreator.terramity.procedures.PurityPendantWhileBaubleIsEquippedTickProcedure;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 4 个清负面效果饰品每 tick 在双端无条件调用 LivingEntity#removeEffect 刷爆 Forge MobEffectEvent.Remove 总线的性能缺陷：
 * 仅在服务端且实体确实携带对应效果时才执行移除，彻底消除每秒 40~120 次无效事件广播。
 */
@Mixin(value = {
        CartonOfMilkWhileBaubleIsEquippedTickProcedure.class,
        CartonOfGlowberryMilkWhileBaubleIsEquippedTickProcedure.class,
        EyeglassesWhileBaubleIsEquippedTickProcedure.class,
        PurityPendantWhileBaubleIsEquippedTickProcedure.class
}, remap = false)
public abstract class CurioRemoveEffectGuardMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;removeEffect(Lnet/minecraft/world/effect/MobEffect;)Z",
                    remap = true
            )
    )
    private static boolean terramitybugfix$removeOnlyIfPresentOnServer(LivingEntity entity, MobEffect effect) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            if (entity.level().isClientSide() || !entity.hasEffect(effect)) {
                return false;
            }
        }
        return entity.removeEffect(effect);
    }
}
