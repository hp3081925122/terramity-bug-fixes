package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.block.MoonstoneLampBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复月石灯（MoonstoneLampBlock）在 canHarvestBlock 中硬编码 instanceof PickaxeItem 的缺陷：
 * 配合数据包补入 minecraft:mineable/pickaxe 标签，改用原版 player.hasCorrectToolForDrops(state) 判定，
 * 全面兼容匠魂、Tetra、通用机械等模块化/跨模组挖掘工具。
 */
@Mixin(value = MoonstoneLampBlock.class, remap = false)
public abstract class MoonstoneLampHarvestMixin {
    @Inject(method = "canHarvestBlock", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$useVanillaToolCheck(
            BlockState state, BlockGetter world, BlockPos pos, Player player, CallbackInfoReturnable<Boolean> cir
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCustomMiningTierCompat)) {
            return;
        }
        cir.setReturnValue(player != null && player.hasCorrectToolForDrops(state));
    }
}
