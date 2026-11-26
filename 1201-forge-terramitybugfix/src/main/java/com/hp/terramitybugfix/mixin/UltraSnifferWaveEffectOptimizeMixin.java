package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.UltraSnifferWaveEffect;
import net.mcreator.terramity.entity.UltraSnifferEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化终极嗅探兽冲击波（UltraSnifferWaveEffect）：替代命令解析风暴并保护基岩、容器与高抗爆方块。
 */
@Mixin(value = UltraSnifferWaveEffect.class, remap = false)
public abstract class UltraSnifferWaveEffectOptimizeMixin {
    @Inject(method = "createShockwave", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$optimizedShockwave(Level world, BlockPos center, int maxRadius, int damage, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeWaveEffects)) {
            return;
        }
        ci.cancel();
        TmBugfixHelpers.executeSafeShockwave(world, center, maxRadius, damage, 1, 0.2, UltraSnifferEntity.class, DamageTypes.MOB_ATTACK);
    }
}
