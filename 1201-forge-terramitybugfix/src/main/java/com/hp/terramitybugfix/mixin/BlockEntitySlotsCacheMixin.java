package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.block.entity.*;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 缓存 Terramity 全部 18 个方块实体 getSlotsForFace(Direction) 的连续槽位索引数组，
 * 消除漏斗与管道每次交互时通过 IntStream.range(0, getContainerSize()).toArray() 产生的短命数组分配。
 */
@Mixin(value = {
        BlackWarpPipeBlockEntity.class,
        BlueFairyJarBlockEntity.class,
        BlueWarpPipeBlockEntity.class,
        CardboardBoxBlockEntity.class,
        CardboardBoxMarkedBlockEntity.class,
        CthonianVoidBlockEntity.class,
        GreenFairyJarBlockEntity.class,
        HexingCircleTileEntity.class,
        MoondrillCannonBlockEntity.class,
        MoonstoneLampBlockEntity.class,
        PinkFairyJarBlockEntity.class,
        RedWarpPipeBlockEntity.class,
        ShadowstepBlockBlockEntity.class,
        SlotMachineTileEntity.class,
        WarpPipeBlockEntity.class,
        WarpTornadoTileEntity.class,
        WhiteWarpPipeBlockEntity.class,
        YellowWarpPipeBlockEntity.class
})
public abstract class BlockEntitySlotsCacheMixin {
    @Inject(method = "getSlotsForFace", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$useCachedSlots(Direction side, CallbackInfoReturnable<int[]> cir) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        int size = ((Container) this).getContainerSize();
        cir.setReturnValue(TmWave3Helper.getCachedSlots(size));
    }
}
