package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import javax.annotation.Nullable;
import net.mcreator.terramity.block.entity.BlackWarpPipeBlockEntity;
import net.mcreator.terramity.block.entity.BlueFairyJarBlockEntity;
import net.mcreator.terramity.block.entity.BlueWarpPipeBlockEntity;
import net.mcreator.terramity.block.entity.CthonianVoidBlockEntity;
import net.mcreator.terramity.block.entity.GreenFairyJarBlockEntity;
import net.mcreator.terramity.block.entity.HexingCircleTileEntity;
import net.mcreator.terramity.block.entity.MoondrillCannonBlockEntity;
import net.mcreator.terramity.block.entity.MoonstoneLampBlockEntity;
import net.mcreator.terramity.block.entity.PinkFairyJarBlockEntity;
import net.mcreator.terramity.block.entity.RedWarpPipeBlockEntity;
import net.mcreator.terramity.block.entity.ShadowstepBlockBlockEntity;
import net.mcreator.terramity.block.entity.SlotMachineTileEntity;
import net.mcreator.terramity.block.entity.WarpPipeBlockEntity;
import net.mcreator.terramity.block.entity.WarpTornadoTileEntity;
import net.mcreator.terramity.block.entity.WhiteWarpPipeBlockEntity;
import net.mcreator.terramity.block.entity.YellowWarpPipeBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 禁用 Terramity 全部 16 个非真实存储容器（仅用于保存 NBT 的伪 ChestMenu 方块实体）的漏斗/管道物品交互能力，
 * 防止漏斗或其他模组物流管道向老虎机、诅咒法阵、跃迁管道、仙灵罐等方块塞入物品后被永久吞没或卡死。
 */
@Mixin({
        BlackWarpPipeBlockEntity.class,
        BlueFairyJarBlockEntity.class,
        BlueWarpPipeBlockEntity.class,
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
public abstract class FakeContainerBlockEntityMixin {
    @Inject(method = "canPlaceItem", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$denyPlaceItem(int index, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canPlaceItemThroughFace", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$denyInsertThroughFace(int index, ItemStack stack, @Nullable Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canTakeItemThroughFace", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$denyExtractThroughFace(int index, ItemStack stack, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getCapability", at = @At("HEAD"), cancellable = true, remap = false)
    private <T> void terramitybugfix$hideFakeItemHandler(Capability<T> capability, @Nullable Direction facing, CallbackInfoReturnable<LazyOptional<T>> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)
                && capability == ForgeCapabilities.ITEM_HANDLER) {
            cir.setReturnValue(LazyOptional.empty());
        }
    }
}
