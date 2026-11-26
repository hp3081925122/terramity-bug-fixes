package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.procedures.BloodContractProcProcedure;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复血之契约事件过程（BloodContractProcProcedure）私有事件重载方法中只读 getOrCreateTag() 产生的空 NBT 污染。
 */
@Mixin(value = BloodContractProcProcedure.class, remap = false)
public abstract class BloodContractReadOnlyNbtMixin {
    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;getOrCreateTag()Lnet/minecraft/nbt/CompoundTag;",
                    remap = true
            )
    )
    private static CompoundTag terramitybugfix$readOnlyTagInBloodContract(ItemStack stack) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixReadOnlyNbtPollution)) {
            return TmBugfixHelpers.getTagReadOnly(stack);
        }
        return stack.getOrCreateTag();
    }
}
