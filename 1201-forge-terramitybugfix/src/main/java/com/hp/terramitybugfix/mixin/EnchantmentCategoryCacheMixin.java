package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 缓存 Terramity 全部 12 种附魔的 EnchantmentCategory#canEnchant(Item) 判定结果：
 * 原模组在每次附魔台/铁砧/JEI 查询时均重复 new 出 3~42 个 ItemStack 数组构建临时 Ingredient，
 * 缓存后每对 (EnchantmentCategory, Item) 仅计算一次，彻底消除高频堆内存分配。
 */
@Mixin(EnchantmentCategory.class)
public abstract class EnchantmentCategoryCacheMixin {
    @Unique
    private static final Map<EnchantmentCategory, Map<Item, Boolean>> TERRAMITY_CACHE = new ConcurrentHashMap<>();
    @Unique
    private static final ThreadLocal<Boolean> COMPUTING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "canEnchant", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$cacheTerramityCategory(Item item, CallbackInfoReturnable<Boolean> cir) {
        if (item == null || Boolean.TRUE.equals(COMPUTING.get())) {
            return;
        }
        EnchantmentCategory self = (EnchantmentCategory) (Object) this;
        if (!self.name().startsWith("terramity_")) {
            return;
        }
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        Map<Item, Boolean> itemMap = TERRAMITY_CACHE.computeIfAbsent(self, k -> new ConcurrentHashMap<>());
        Boolean cached = itemMap.get(item);
        if (cached != null) {
            cir.setReturnValue(cached);
            return;
        }
        COMPUTING.set(Boolean.TRUE);
        boolean result;
        try {
            result = self.canEnchant(item);
        } finally {
            COMPUTING.set(Boolean.FALSE);
        }
        itemMap.put(item, result);
        cir.setReturnValue(result);
    }
}
