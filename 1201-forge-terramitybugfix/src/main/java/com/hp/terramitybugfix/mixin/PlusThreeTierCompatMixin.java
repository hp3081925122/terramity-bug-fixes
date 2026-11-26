package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.procedures.PlusThreeOrBetterProcedure;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 扩展 PlusThreeOrBetterProcedure 高阶方块挖掘判定，兼容匠魂、Tetra 与高阶模组工具。
 */
@Mixin(value = PlusThreeOrBetterProcedure.class, remap = false)
public abstract class PlusThreeTierCompatMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$compatPlusThreeTier(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCustomMiningTierCompat)) {
            cir.setReturnValue(TmBugfixHelpers.canHarvestCustomTier(entity, 7));
        }
    }
}
