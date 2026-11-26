package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.item.OcarinaOfPowerItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复力量陶笛（OcarinaOfPowerItem#getUseDuration）只读查询 songID 时误调用 getOrCreateTag() 的空 NBT 污染。
 */
@Mixin(OcarinaOfPowerItem.class)
public abstract class OcarinaUseDurationNbtMixin {
    @Redirect(
            method = "getUseDuration",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;getOrCreateTag()Lnet/minecraft/nbt/CompoundTag;"
            )
    )
    private CompoundTag terramitybugfix$readOnlySongIdTag(ItemStack stack) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixReadOnlyNbtPollution)) {
            return TmBugfixHelpers.getTagReadOnly(stack);
        }
        return stack.getOrCreateTag();
    }
}
