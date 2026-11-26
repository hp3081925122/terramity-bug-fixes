package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.HellfireReloadMathProcedure;
import net.mcreator.terramity.procedures.OlympusReloadMathProcedure;
import net.mcreator.terramity.procedures.PumpActionReloadMathProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 加固 3 种霰弹枪逐发装弹延时回调（Hellfire / Olympus / PumpAction）：
 * 回调触发前校验实体存活、物品栈未丢弃且仍持有该枪械，并防止装弹量突破 maxAmmo 上限。
 */
@Mixin(value = {
        HellfireReloadMathProcedure.class,
        OlympusReloadMathProcedure.class,
        PumpActionReloadMathProcedure.class
}, remap = false)
public abstract class ShotgunReloadMathGuardMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$guardDelayedShellLoad(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        if (entity == null || !entity.isAlive() || entity.isRemoved() || itemstack == null || itemstack.isEmpty()) {
            ci.cancel();
            return;
        }
        if (entity instanceof LivingEntity lv && lv.getMainHandItem() != itemstack && lv.getOffhandItem() != itemstack) {
            ci.cancel();
            return;
        }
        double maxAmmo = itemstack.getTag() != null ? itemstack.getTag().getDouble("maxAmmo") : 0.0;
        double loaded = itemstack.getTag() != null ? itemstack.getTag().getDouble("ammoLoaded") : 0.0;
        if (maxAmmo > 0.0 && loaded >= maxAmmo) {
            ci.cancel();
        }
    }
}
