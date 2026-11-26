package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.UvogreWaveEffect;
import net.mcreator.terramity.procedures.UvogreSlamShockwaveProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 UvogreSlamShockwaveProcedure：跳过两次无意义的空字符串命令执行，并在强转 Level 前进行类型校验。
 */
@Mixin(value = UvogreSlamShockwaveProcedure.class, remap = false)
public abstract class UvogreShockwaveCastMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeUvogreShockwave(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeWaveEffects)) {
            return;
        }
        ci.cancel();
        if (entity != null && world instanceof Level level) {
            BlockPos center = BlockPos.containing(x, y - 1.0, z);
            UvogreWaveEffect.createShockwave(level, center, 8, 25);
        }
    }
}
