package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.entity.SuperSnifferEntity;
import net.mcreator.terramity.procedures.SuperSnifferItIsStruckByLightningProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 为 SuperSnifferItIsStruckByLightningProcedure 增加幂等转化锁，防止单次雷击多次回调生成多只究极嗅探兽（UltraSniffer）。
 */
@Mixin(value = SuperSnifferItIsStruckByLightningProcedure.class, remap = false)
public abstract class SuperSnifferLightningIdempotentFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$guardLightningTransform(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixSuperSnifferLightningSpawn)) {
            return;
        }
        if (!(entity instanceof SuperSnifferEntity sniffer)) {
            return;
        }
        if (world == null || world.isClientSide() || !sniffer.isAlive() || sniffer.isRemoved()) {
            ci.cancel();
            return;
        }
        if (sniffer.getPersistentData().getBoolean("tm_ultra_transformed")) {
            ci.cancel();
            return;
        }
        if (Boolean.TRUE.equals(sniffer.getEntityData().get(SuperSnifferEntity.DATA_phase_two))
                && sniffer.getHealth() <= sniffer.getMaxHealth() * 0.1F) {
            sniffer.getPersistentData().putBoolean("tm_ultra_transformed", true);
        }
    }
}
