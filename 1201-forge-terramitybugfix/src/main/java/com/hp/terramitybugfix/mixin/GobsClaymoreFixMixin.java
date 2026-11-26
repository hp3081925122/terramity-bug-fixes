package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.GobsClaymoreRightclickedProcedure;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 GobsClaymoreRightclickedProcedure 创造模式下仍扣除耐久且在客户端误扣耐久的问题。
 */
@Mixin(value = GobsClaymoreRightclickedProcedure.class, remap = false)
public abstract class GobsClaymoreFixMixin {
    @Unique
    private static final ThreadLocal<Boolean> SKIP_HURT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "execute", at = @At("HEAD"))
    private static void terramitybugfix$markSkipHurt(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        boolean skip = TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)
                && (world == null || world.isClientSide() || (entity instanceof Player p && p.getAbilities().instabuild));
        SKIP_HURT.set(skip);
    }

    @Inject(method = "execute", at = @At("RETURN"))
    private static void terramitybugfix$clearSkipHurt(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        SKIP_HURT.remove();
    }

    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;hurt(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;)Z",
                    remap = true
            )
    )
    private static boolean terramitybugfix$respectCreativeAndServer(
            ItemStack stack, int amount, RandomSource random, ServerPlayer sp
    ) {
        if (Boolean.TRUE.equals(SKIP_HURT.get())) {
            return false;
        }
        return stack.hurt(amount, random, sp);
    }
}
