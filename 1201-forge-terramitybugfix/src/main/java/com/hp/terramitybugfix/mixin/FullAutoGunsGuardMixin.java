package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModEnchantments;
import net.mcreator.terramity.procedures.AdvancedAutomaticRifleRightclickedProcedure;
import net.mcreator.terramity.procedures.GaiasTempestRightclickedProcedure;
import net.mcreator.terramity.procedures.NihilityRightclickedProcedure;
import net.mcreator.terramity.procedures.StairwayToHeavenRightclickedProcedure;
import net.mcreator.terramity.procedures.TitanomachyRightclickedProcedure;
import net.mcreator.terramity.procedures.VulcanRightclickedProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 6 把全自动递归枪械的连点叠加射速漏洞与切枪/切维度/死亡后继续开火缺陷：
 * 1. 每名玩家同一把全自动枪同时仅允许存在一条有效连射令牌，连点右键不再叠加并行递归；
 * 2. 延时回调执行前强制校验存活、同维度、仍按住左/右键且仍手持同把枪械。
 */
@Mixin(value = {
        AdvancedAutomaticRifleRightclickedProcedure.class,
        NihilityRightclickedProcedure.class,
        StairwayToHeavenRightclickedProcedure.class,
        TitanomachyRightclickedProcedure.class,
        VulcanRightclickedProcedure.class,
        GaiasTempestRightclickedProcedure.class
}, remap = false)
public abstract class FullAutoGunsGuardMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$guardFullAutoEntry(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        if (entity == null || itemstack == null || itemstack.isEmpty() || !(world instanceof Level level) || level.isClientSide()) {
            return;
        }
        if (entity.isShiftKeyDown()) {
            return;
        }
        if (itemstack.getTag() == null || itemstack.getTag().getDouble("ammoLoaded") <= 0.0) {
            return;
        }
        if (EnchantmentHelper.getItemEnchantmentLevel(TerramityModEnchantments.SEMI_AUTO.get(), itemstack) != 0) {
            return;
        }
        long token = TmWave3Helper.acquireFullAutoToken(entity, itemstack.getItem(), level.getGameTime(), 3);
        if (token < 0L) {
            ci.cancel();
            return;
        }
        TmWave3Helper.setCurrentFullAutoCtx(entity, itemstack.getItem(), itemstack, token);
    }

    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/mcreator/terramity/TerramityMod;queueServerWork(ILjava/lang/Runnable;)V"
            )
    )
    private static void terramitybugfix$wrapFullAutoStep(int tick, Runnable action) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            TerramityMod.queueServerWork(tick, action);
            return;
        }
        TerramityMod.queueServerWork(tick, TmWave3Helper.wrapFullAutoAction(tick, action));
    }

    @Inject(method = "execute", at = @At("RETURN"))
    private static void terramitybugfix$clearFullAutoCtx(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        TmWave3Helper.clearCurrentFullAutoCtx();
    }
}
