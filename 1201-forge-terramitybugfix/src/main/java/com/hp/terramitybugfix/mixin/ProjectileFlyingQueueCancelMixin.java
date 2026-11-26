package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.procedures.AntiGravityRoundProjectileWhileProjectileFlyingTickProcedure;
import net.mcreator.terramity.procedures.EnderswapProjectileWhileProjectileFlyingTickProcedure;
import net.mcreator.terramity.procedures.FireballProjectileWhileProjectileFlyingTickProcedure;
import net.mcreator.terramity.procedures.LaserProjectileWhileProjectileFlyingTickProcedure;
import net.mcreator.terramity.procedures.OnyxBlastProjectileWhileProjectileFlyingTickProcedure;
import net.mcreator.terramity.procedures.RazorLeafWhileProjectileFlyingTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 消除 6 种弹射物飞行 tick 过程每帧向 TerramityMod.workQueue 塞入销毁任务导致的队列雪崩：
 * 销毁时机已由 ProjectileCommonSafetyMixin 按各弹种精确 tickCount（80/120/160）零分配接管。
 */
@Mixin(value = {
        AntiGravityRoundProjectileWhileProjectileFlyingTickProcedure.class,
        EnderswapProjectileWhileProjectileFlyingTickProcedure.class,
        FireballProjectileWhileProjectileFlyingTickProcedure.class,
        LaserProjectileWhileProjectileFlyingTickProcedure.class,
        OnyxBlastProjectileWhileProjectileFlyingTickProcedure.class,
        RazorLeafWhileProjectileFlyingTickProcedure.class
}, remap = false)
public abstract class ProjectileFlyingQueueCancelMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/mcreator/terramity/TerramityMod;queueServerWork(ILjava/lang/Runnable;)V"
            )
    )
    private static void terramitybugfix$skipPerTickDiscardQueue(int tick, Runnable action) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            TerramityMod.queueServerWork(tick, action);
        }
    }
}
