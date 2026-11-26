package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.block.VoidGlassBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 补齐虚空玻璃（VoidGlassBlock）缺失的透明方块渲染属性：
 * 透射天光、空视觉遮挡形体、环境光不发黑以及相邻同类玻璃面剔除，修复放置时出现 X-Ray 透视缝与黑墙问题。
 */
@Mixin(VoidGlassBlock.class)
public abstract class VoidGlassTransparencyMixin extends Block {
    protected VoidGlassTransparencyMixin(Properties properties) {
        super(properties);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits) || super.propagatesSkylightDown(state, level, pos);
    }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits) ? Shapes.empty() : super.getVisualShape(state, level, pos, context);
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits) ? 1.0F : super.getShadeBrightness(state, level, pos);
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits) && adjacentState.is(this)) {
            return true;
        }
        return super.skipRendering(state, adjacentState, side);
    }
}
