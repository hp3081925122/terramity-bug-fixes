package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.block.BombFlowerEmptyBlock;
import net.mcreator.terramity.block.BombFlowerReadyBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraftforge.common.PlantType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 将炸弹花（空/成熟）的 PlantType 由 CROP 改为 PLAINS，修复其无法在草方块和泥土上种植的问题。
 */
@Mixin(value = {BombFlowerEmptyBlock.class, BombFlowerReadyBlock.class}, remap = false)
public abstract class BombFlowerPlantTypeMixin {
    @Inject(method = "getPlantType", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$usePlainsPlantType(BlockGetter world, BlockPos pos, CallbackInfoReturnable<PlantType> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            cir.setReturnValue(PlantType.PLAINS);
        }
    }
}
