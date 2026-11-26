package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmLocalizationHelper;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 将 18 个 Terramity 方块实体硬编码英文的 getDefaultName 与 getDisplayName 转为可翻译本地化组件。
 */
@Mixin({
        net.mcreator.terramity.block.entity.BlackWarpPipeBlockEntity.class,
        net.mcreator.terramity.block.entity.BlueFairyJarBlockEntity.class,
        net.mcreator.terramity.block.entity.BlueWarpPipeBlockEntity.class,
        net.mcreator.terramity.block.entity.CardboardBoxBlockEntity.class,
        net.mcreator.terramity.block.entity.CardboardBoxMarkedBlockEntity.class,
        net.mcreator.terramity.block.entity.CthonianVoidBlockEntity.class,
        net.mcreator.terramity.block.entity.GreenFairyJarBlockEntity.class,
        net.mcreator.terramity.block.entity.HexingCircleTileEntity.class,
        net.mcreator.terramity.block.entity.MoondrillCannonBlockEntity.class,
        net.mcreator.terramity.block.entity.MoonstoneLampBlockEntity.class,
        net.mcreator.terramity.block.entity.PinkFairyJarBlockEntity.class,
        net.mcreator.terramity.block.entity.RedWarpPipeBlockEntity.class,
        net.mcreator.terramity.block.entity.ShadowstepBlockBlockEntity.class,
        net.mcreator.terramity.block.entity.SlotMachineTileEntity.class,
        net.mcreator.terramity.block.entity.WarpPipeBlockEntity.class,
        net.mcreator.terramity.block.entity.WarpTornadoTileEntity.class,
        net.mcreator.terramity.block.entity.WhiteWarpPipeBlockEntity.class,
        net.mcreator.terramity.block.entity.YellowWarpPipeBlockEntity.class
})
public abstract class BlockEntityNamesLocalizationMixin {
    @Inject(method = "getDefaultName", at = @At("RETURN"), cancellable = true)
    private void terramitybugfix$localizeDefaultName(CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(TmLocalizationHelper.localizeBlockEntityName(this.getClass().getName(), cir.getReturnValue()));
    }

    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void terramitybugfix$localizeDisplayName(CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(TmLocalizationHelper.localizeBlockEntityName(this.getClass().getName(), cir.getReturnValue()));
    }
}
