package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.WaveEffect;
import net.mcreator.terramity.entity.GundalfEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化 Gundalf 冲击波（WaveEffect）：用原生粒子与方块实体替代每格 3 条命令解析，并保护基岩、容器与高抗爆方块。
 */
@Mixin(value = WaveEffect.class, remap = false)
public abstract class WaveEffectOptimizeMixin {
    @Inject(method = "createShockwave", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$optimizedShockwave(Level world, BlockPos center, int maxRadius, int damage, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeWaveEffects)) {
            return;
        }
        ci.cancel();
        TmBugfixHelpers.executeSafeShockwave(world, center, maxRadius, damage, 2, 0.4, GundalfEntity.class, DamageTypes.FALL);
    }
}
