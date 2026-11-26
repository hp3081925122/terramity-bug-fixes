package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmExplosiveProjectileHelper;
import net.mcreator.terramity.procedures.RocketProjectileProjectileHitsBlockProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复火箭弹命中方块：支持无主火箭弹正常引爆销毁，并尊重爆炸游戏规则与容器/不可破坏方块保护。
 */
@Mixin(value = RocketProjectileProjectileHitsBlockProcedure.class, remap = false)
public abstract class RocketHitFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeRocketHit(
            LevelAccessor world, double x, double y, double z, Entity entity, Entity immediatesourceentity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosiveProjectileNullOwner)) {
            return;
        }
        ci.cancel();
        TmExplosiveProjectileHelper.handleHit(world, x, y, z, entity, immediatesourceentity, false, 2.5, 16.0F, 3.0F, 50, 1.0, 0.15, 0.25, 4);
    }
}
