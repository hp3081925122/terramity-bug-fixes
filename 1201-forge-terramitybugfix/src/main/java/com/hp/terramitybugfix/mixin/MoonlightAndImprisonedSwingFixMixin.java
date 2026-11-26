package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.GuidingMoonlightEntitySwingsItemProcedure;
import net.mcreator.terramity.procedures.SwordOfTheImprisonedEntitySwingsItemProcedure;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复月光引导剑与囚禁之剑在未充能状态下挥动时调用 getOrCreateTag().getBoolean("charged") 向武器写入空 {} NBT 污染的问题。
 */
@Mixin(value = {
        GuidingMoonlightEntitySwingsItemProcedure.class,
        SwordOfTheImprisonedEntitySwingsItemProcedure.class
}, remap = false)
public abstract class MoonlightAndImprisonedSwingFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$skipUnchargedNbtCreation(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixReadOnlyNbtPollution)) {
            return;
        }
        if (!(entity instanceof LivingEntity lv)) {
            ci.cancel();
            return;
        }
        ItemStack main = lv.getMainHandItem();
        CompoundTag tag = main.getTag();
        if (tag == null || !tag.getBoolean("charged")) {
            ci.cancel();
        }
    }
}
