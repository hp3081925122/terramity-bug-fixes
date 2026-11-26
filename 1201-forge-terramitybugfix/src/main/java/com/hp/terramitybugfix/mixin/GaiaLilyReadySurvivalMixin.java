package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.block.GaiaLilyReadyBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复成熟盖亚百合（GaiaLilyReadyBlock）仅允许生存在苔藓块上，而未成熟形态（PlantType.CAVE）可种植在泥土/草方块/完整石头上，
 * 导致成熟后一发生邻居更新便瞬间崩碎的问题。
 */
@Mixin(GaiaLilyReadyBlock.class)
public abstract class GaiaLilyReadySurvivalMixin {
    @Inject(method = "mayPlaceOn", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$matchImmatureSoilRules(BlockState groundState, BlockGetter worldIn, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        if (groundState.is(Blocks.MOSS_BLOCK)
                || groundState.is(BlockTags.DIRT)
                || groundState.is(Blocks.FARMLAND)
                || groundState.isFaceSturdy(worldIn, pos, Direction.UP)) {
            cir.setReturnValue(true);
        }
    }
}
