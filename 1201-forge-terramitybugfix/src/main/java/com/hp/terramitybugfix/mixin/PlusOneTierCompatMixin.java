package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.procedures.PlusOneOrBetterProcedure;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 扩展 +1 阶挖掘判定（PlusOneOrBetterProcedure）：除原生标签外兼容更高阶模组镐与高阶模块化工具。
 */
@Mixin(value = PlusOneOrBetterProcedure.class, remap = false)
public abstract class PlusOneTierCompatMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$compatPlusOneTier(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCustomMiningTierCompat)) {
            cir.setReturnValue(TmBugfixHelpers.canHarvestCustomTier(entity, 5));
        }
    }
}
