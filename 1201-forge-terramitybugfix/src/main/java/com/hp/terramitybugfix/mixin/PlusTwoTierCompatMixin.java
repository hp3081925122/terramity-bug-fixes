package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.procedures.PlusTwoOrBetterProcedure;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 扩展 +2 阶挖掘判定（PlusTwoOrBetterProcedure）：除原生标签外兼容顶级模组镐与顶级模块化工具。
 */
@Mixin(value = PlusTwoOrBetterProcedure.class, remap = false)
public abstract class PlusTwoTierCompatMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$compatPlusTwoTier(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCustomMiningTierCompat)) {
            cir.setReturnValue(TmBugfixHelpers.canHarvestCustomTier(entity, 6));
        }
    }
}
