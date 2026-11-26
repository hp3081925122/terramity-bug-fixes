package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.BloodContractButtonConditionProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复血契签名按钮条件（BloodContractButtonConditionProcedure）：
 * 主副手均未持有血契时必须返回 false（原逻辑错误落底返回 true），同时避免只读路径写入空 NBT。
 */
@Mixin(value = BloodContractButtonConditionProcedure.class, remap = false)
public abstract class BloodContractButtonFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$requireHoldingBloodContract(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            return;
        }
        if (!(entity instanceof LivingEntity lv)) {
            cir.setReturnValue(false);
            return;
        }
        ItemStack main = lv.getMainHandItem();
        if (main.is(TerramityModItems.BLOOD_CONTRACT.get())) {
            boolean signed = main.hasTag() && main.getTag().getBoolean("signed");
            cir.setReturnValue(!signed);
            return;
        }
        ItemStack off = lv.getOffhandItem();
        if (off.is(TerramityModItems.BLOOD_CONTRACT.get())) {
            boolean signed = off.hasTag() && off.getTag().getBoolean("signed");
            cir.setReturnValue(!signed);
            return;
        }
        cir.setReturnValue(false);
    }
}
