package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.Collections;
import java.util.List;
import net.mcreator.terramity.potion.HexedMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 禁止牛奶误触发诅咒（HexedMobEffect）提前引爆半血惩罚。
 */
@Mixin(HexedMobEffect.class)
public abstract class HexedMobEffectMixin extends MobEffect {
    protected HexedMobEffectMixin(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public List<ItemStack> getCurativeItems() {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return Collections.emptyList();
        }
        return super.getCurativeItems();
    }
}
