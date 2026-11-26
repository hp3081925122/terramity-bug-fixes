package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 3 处生存模式检查匿名内部类直接引用客户端 Minecraft.getInstance() 的专用服务端崩溃隐患。
 */
@Mixin(targets = {
        "net.mcreator.terramity.procedures.EmbeddedSwordOnBlockRightClickedProcedure$2",
        "net.mcreator.terramity.procedures.OreXPProcedure$1",
        "net.mcreator.terramity.procedures.UniversalTranscendenceEffectStartedappliedProcedure$1"
}, remap = false)
public abstract class SurvivalGamemodeCheckMixin {
    @Inject(method = "checkGamemode", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$checkSurvivalSafe(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(TmBugfixHelpers.isSurvivalSafe(entity));
    }
}
