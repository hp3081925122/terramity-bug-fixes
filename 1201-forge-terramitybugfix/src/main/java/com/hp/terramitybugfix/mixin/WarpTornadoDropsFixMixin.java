package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.Collections;
import java.util.List;
import net.mcreator.terramity.block.WarpTornadoBlock;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 WarpTornadoBlock#getDrops 返回含空气物品 [ItemStack(Blocks.AIR)] 列表的问题，改为返回空列表。
 */
@Mixin(WarpTornadoBlock.class)
public abstract class WarpTornadoDropsFixMixin {
    @Inject(method = "getDrops", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$returnEmptyDrops(BlockState state, LootParams.Builder builder, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            cir.setReturnValue(Collections.emptyList());
        }
    }
}
