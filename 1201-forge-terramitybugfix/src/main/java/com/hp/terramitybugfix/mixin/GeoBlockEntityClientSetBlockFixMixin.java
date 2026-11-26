package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.block.entity.HexingCircleTileEntity;
import net.mcreator.terramity.block.entity.SlotMachineTileEntity;
import net.mcreator.terramity.block.entity.WarpTornadoTileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 阻止 GeckoLib 方块实体（老虎机、诅咒法阵、跃迁龙卷）在客户端渲染线程 procedurePredicate 中调用 level.setBlock 破坏客户端区块状态或触发空指针。
 */
@Mixin(value = {SlotMachineTileEntity.class, HexingCircleTileEntity.class, WarpTornadoTileEntity.class}, remap = false)
public abstract class GeoBlockEntityClientSetBlockFixMixin {
    @Redirect(
            method = "procedurePredicate",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z",
                    remap = true
            )
    )
    private boolean terramitybugfix$neverMutateClientBlockStateInRenderer(Level level, BlockPos pos, BlockState state, int flags) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            if (level == null || level.isClientSide()) {
                return false;
            }
        }
        return level != null && level.setBlock(pos, state, flags);
    }
}
