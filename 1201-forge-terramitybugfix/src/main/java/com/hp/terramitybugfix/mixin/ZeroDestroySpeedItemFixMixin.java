package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.item.AntiGravityRoundProjectileItem;
import net.mcreator.terramity.item.AntimatterRoundProjectileItem;
import net.mcreator.terramity.item.BombFlowerItemItem;
import net.mcreator.terramity.item.CopperRoundProjectileItem;
import net.mcreator.terramity.item.DaemoniumShotshellProjectileItem;
import net.mcreator.terramity.item.DimliteRoundProjectileItem;
import net.mcreator.terramity.item.EnderswapProjectileItem;
import net.mcreator.terramity.item.FireballProjectileItem;
import net.mcreator.terramity.item.FlareGunProjectileItem;
import net.mcreator.terramity.item.GoldRoundProjectileItem;
import net.mcreator.terramity.item.GunkshotProjectileItem;
import net.mcreator.terramity.item.HolyRoundProjectileItem;
import net.mcreator.terramity.item.OnyxBlastProjectileItem;
import net.mcreator.terramity.item.ShadowflameBulletItem;
import net.mcreator.terramity.item.SoulshotProjectileItem;
import net.mcreator.terramity.item.SuppressedGoldRoundItem;
import net.mcreator.terramity.item.ThrowingBombItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 17 个 Terramity 投掷物与弹射物物品类在 getDestroySpeed 中返回 0.0F 的缺陷（MCR-62）：
 * 恢复与原版 Item 一致的默认挖掘速度 1.0F，避免玩家手持这些物品时对非瞬破方块破坏进度恒为 0。
 */
@Mixin(value = {
        BombFlowerItemItem.class,
        ThrowingBombItem.class,
        AntiGravityRoundProjectileItem.class,
        AntimatterRoundProjectileItem.class,
        CopperRoundProjectileItem.class,
        DaemoniumShotshellProjectileItem.class,
        DimliteRoundProjectileItem.class,
        EnderswapProjectileItem.class,
        FireballProjectileItem.class,
        FlareGunProjectileItem.class,
        GoldRoundProjectileItem.class,
        GunkshotProjectileItem.class,
        HolyRoundProjectileItem.class,
        OnyxBlastProjectileItem.class,
        ShadowflameBulletItem.class,
        SoulshotProjectileItem.class,
        SuppressedGoldRoundItem.class
})
public abstract class ZeroDestroySpeedItemFixMixin {
    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$restoreDefaultDestroySpeed(
            ItemStack stack,
            BlockState state,
            CallbackInfoReturnable<Float> cir
    ) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            cir.setReturnValue(1.0F);
        }
    }
}
