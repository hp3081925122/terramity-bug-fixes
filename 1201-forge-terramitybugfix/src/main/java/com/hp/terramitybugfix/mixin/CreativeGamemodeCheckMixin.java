package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 6 处创造模式检查匿名内部类直接引用客户端 Minecraft.getInstance() 的专用服务端崩溃隐患。
 */
@Mixin(targets = {
        "net.mcreator.terramity.procedures.AdvancedBurstRifleRightclickedProcedure$2",
        "net.mcreator.terramity.procedures.AdvancedBurstRifleRightclickedProcedure$3",
        "net.mcreator.terramity.procedures.EmbeddedSwordOnBlockRightClickedProcedure$1",
        "net.mcreator.terramity.procedures.IsSurvivalProcedure$1",
        "net.mcreator.terramity.procedures.MakeWizardLookAtVictimProcedure$1",
        "net.mcreator.terramity.procedures.StygianSoulEntityTickProcedure$1"
}, remap = false)
public abstract class CreativeGamemodeCheckMixin {
    @Inject(method = "checkGamemode", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$checkCreativeSafe(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(TmBugfixHelpers.isCreativeSafe(entity));
    }
}
