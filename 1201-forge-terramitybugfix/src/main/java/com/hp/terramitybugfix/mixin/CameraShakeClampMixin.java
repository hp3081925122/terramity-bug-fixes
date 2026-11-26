package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.TremblingOnEffectActiveTickProcedure;
import net.mcreator.terramity.procedures.TremorOnEffectActiveTickProcedure;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复震颤/震动视角效果（Trembling / Tremor）：
 * 1. 仅在客户端为玩家施加镜头抖动，避免双端独立随机造成视角剧烈回弹；
 * 2. 将 xRot（俯仰角）严格钳制在 [-90, 90]，防止画面倒置翻转。
 */
@Mixin(value = {
        TremblingOnEffectActiveTickProcedure.class,
        TremorOnEffectActiveTickProcedure.class
}, remap = false)
public abstract class CameraShakeClampMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$skipServerPlayerRandomShake(Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        if (entity instanceof Player && !entity.level().isClientSide()) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;setXRot(F)V",
                    remap = true
            )
    )
    private static void terramitybugfix$clampPitch(Entity entity, float pitch) {
        entity.setXRot(Mth.clamp(pitch, -90.0F, 90.0F));
    }
}
