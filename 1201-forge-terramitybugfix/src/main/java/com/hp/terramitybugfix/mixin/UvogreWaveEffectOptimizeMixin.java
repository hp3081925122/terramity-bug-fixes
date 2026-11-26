package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.UvogreWaveEffect;
import net.mcreator.terramity.entity.UvogreEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化食人魔冲击波（UvogreWaveEffect）：替代命令解析风暴并保护基岩、容器与高抗爆方块。
 */
@Mixin(value = UvogreWaveEffect.class, remap = false)
public abstract class UvogreWaveEffectOptimizeMixin {
    @Inject(method = "createShockwave", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$optimizedShockwave(Level world, BlockPos center, int maxRadius, int damage, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeWaveEffects)) {
            return;
        }
        ci.cancel();
        TmBugfixHelpers.executeSafeShockwave(world, center, maxRadius, damage, 2, 0.5, UvogreEntity.class, DamageTypes.FALL);
    }
}
