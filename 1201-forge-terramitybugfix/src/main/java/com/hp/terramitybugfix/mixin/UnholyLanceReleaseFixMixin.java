package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.item.UnholyLanceItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 UnholyLanceItem#releaseUsing 同一次投掷扣双倍耐久的问题：
 * 原代码已通过 itemstack.hurtAndBreak(1, ...) 扣除耐久，随后又对同一物品栈 stack.hurt(1, ...) 再扣一次。
 */
@Mixin(UnholyLanceItem.class)
public abstract class UnholyLanceReleaseFixMixin {
    @Redirect(
            method = "releaseUsing",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;hurt(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;)Z"
            )
    )
    private boolean terramitybugfix$skipDuplicateReleaseDurability(ItemStack stack, int amount, RandomSource random, ServerPlayer player) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return stack.isEmpty();
        }
        return stack.hurt(amount, random, player);
    }
}
