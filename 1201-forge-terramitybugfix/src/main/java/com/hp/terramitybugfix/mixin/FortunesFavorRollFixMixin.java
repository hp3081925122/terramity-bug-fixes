package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.procedures.FortunesFavorRollProcedure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化 FortunesFavorRollProcedure：
 * 原代码单次装弹会向全局 workQueue 塞入 193 个独立延时闭包；改为由 TmWave3Helper 单状态条目统一驱动滚轮与停槽音效。
 */
@Mixin(value = FortunesFavorRollProcedure.class, remap = false)
public abstract class FortunesFavorRollFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$singleStateFortuneRoll(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (world instanceof ServerLevel serverLevel && entity != null && itemstack != null && !itemstack.isEmpty()) {
            TmWave3Helper.startFortunesFavorRoll(serverLevel, entity, itemstack);
        }
    }
}
