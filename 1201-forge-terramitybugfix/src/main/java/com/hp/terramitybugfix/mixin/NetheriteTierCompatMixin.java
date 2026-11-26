package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.procedures.NetheriteOrBetterProcedure;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 扩展下界合金级挖掘判定（NetheriteOrBetterProcedure）：除原生标签外兼容匠魂/Tetra/通用机械等下界合金及以上工具。
 */
@Mixin(value = NetheriteOrBetterProcedure.class, remap = false)
public abstract class NetheriteTierCompatMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$compatNetheriteTier(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCustomMiningTierCompat)) {
            cir.setReturnValue(TmBugfixHelpers.canHarvestCustomTier(entity, 4));
        }
    }
}
