package com.hp.terramitybugfix.mixin;

import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.MirroringProcProcedure;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 根治 MirroringProcProcedure 的 100% 无限递归 StackOverflowError 崩服漏洞：
 * 原实现在 LivingHurtEvent 中使用原始 DamageSource（其攻击者仍为 sourceentity 自身）再次调用 sourceentity.hurt(...)，
 * 立刻重入同一事件并无限递归直至栈溢出。此处增加线程级重入锁、服务端校验与存活/正伤害校验。
 */
@Mixin(value = MirroringProcProcedure.class, remap = false)
public abstract class MirroringProcFixMixin {
    @Unique
    private static final ThreadLocal<Boolean> TERRAMITYBUGFIX$IN_MIRROR_HURT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;D)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$guardMirroringRecursion(
            Event event, DamageSource damagesource, Entity sourceentity, double amount, CallbackInfo ci
    ) {
        ci.cancel();
        if (damagesource == null || sourceentity == null || amount <= 0.0 || sourceentity.level().isClientSide()) {
            return;
        }
        if (Boolean.TRUE.equals(TERRAMITYBUGFIX$IN_MIRROR_HURT.get())) {
            return;
        }
        if (sourceentity instanceof LivingEntity living
                && living.isAlive()
                && living.hasEffect(TerramityModMobEffects.MIRRORING.get())) {
            float reflected = (float) (amount * 0.5);
            if (reflected <= 0.0F) {
                return;
            }
            TERRAMITYBUGFIX$IN_MIRROR_HURT.set(Boolean.TRUE);
            try {
                // 使用去除攻击者归属的同类型伤害源，防止其他反伤监听器再度将其识别为自身攻击而连锁递归
                DamageSource mirrorSource = new DamageSource(damagesource.typeHolder());
                living.hurt(mirrorSource, reflected);
            } finally {
                TERRAMITYBUGFIX$IN_MIRROR_HURT.set(Boolean.FALSE);
            }
        }
    }
}
