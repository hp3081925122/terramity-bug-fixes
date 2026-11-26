package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.procedures.FortunesFavorRollProcedure;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 FortunesFavorRollProcedure 延迟回调 lambda 中只读 getOrCreateTag() 产生的空 NBT 污染。
 */
@Mixin(value = FortunesFavorRollProcedure.class, remap = false)
public abstract class FortunesFavorReadOnlyNbtMixin {
    @Redirect(
            method = {"lambda$execute$3", "lambda$execute$4", "lambda$execute$5"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;getOrCreateTag()Lnet/minecraft/nbt/CompoundTag;",
                    remap = true
            )
    )
    private static CompoundTag terramitybugfix$readOnlyTagInRoll(ItemStack stack) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixReadOnlyNbtPollution)) {
            return TmBugfixHelpers.getTagReadOnly(stack);
        }
        return stack.getOrCreateTag();
    }
}
