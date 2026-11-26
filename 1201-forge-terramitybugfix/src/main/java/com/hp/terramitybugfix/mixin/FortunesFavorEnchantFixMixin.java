package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.FortunesFavorRightclickedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * 修复 FortunesFavorRightclickedProcedure 两处附魔数值失效缺陷：
 * 1. 快速装弹（RAPID_RELOAD）分支冷却时间原被错写为与无附魔相同的 140 tick，修正为 128 tick 与动画及滚轮对齐；
 * 2. 独头弹改装（SLUG_CONVERSION）分支在霰弹槽位（slotSum==8）仅发射 1 枚弹丸却沿用单弹丸倍率 1.5（而非 8 弹丸等效的 9.0），导致附魔反降伤害。
 */
@Mixin(value = FortunesFavorRightclickedProcedure.class, remap = false)
public abstract class FortunesFavorEnchantFixMixin {
    @ModifyConstant(method = "execute", constant = @Constant(doubleValue = 140.0, ordinal = 0))
    private static double terramitybugfix$fixRapidReloadCooldown(double original) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return 128.0;
        }
        return original;
    }

    @ModifyConstant(method = "execute", constant = @Constant(doubleValue = 1.5, ordinal = 0))
    private static double terramitybugfix$fixSlugDamageMultiplier(double original) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return 9.0;
        }
        return original;
    }
}
