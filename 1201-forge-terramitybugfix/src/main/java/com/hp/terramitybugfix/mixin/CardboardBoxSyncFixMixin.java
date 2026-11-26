package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.block.entity.CardboardBoxBlockEntity;
import net.mcreator.terramity.block.entity.CardboardBoxMarkedBlockEntity;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复纸板箱（CardboardBox / CardboardBoxMarked）在区块同步 getUpdateTag 时下发全部 18 格物品 NBT 导致的带宽浪费与 Chunk Ban 风险。
 */
@Mixin({CardboardBoxBlockEntity.class, CardboardBoxMarkedBlockEntity.class})
public abstract class CardboardBoxSyncFixMixin {
    @Inject(method = "getUpdateTag", at = @At("RETURN"))
    private void terramitybugfix$stripInventoryFromChunkSync(CallbackInfoReturnable<CompoundTag> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            CompoundTag tag = cir.getReturnValue();
            if (tag != null) {
                tag.remove("Items");
            }
        }
    }
}
