package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmExplosiveProjectileHelper;
import net.mcreator.terramity.procedures.SafeMeteorProjectileHitsBlockProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复安全版陨石弹射物命中方块：发射者为 null 时仍可正常引爆并销毁弹射物。
 */
@Mixin(value = SafeMeteorProjectileHitsBlockProcedure.class, remap = false)
public abstract class SafeMeteorHitFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeMeteorHit(
            LevelAccessor world, double x, double y, double z, Entity entity, Entity immediatesourceentity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosiveProjectileNullOwner)) {
            return;
        }
        ci.cancel();
        TmExplosiveProjectileHelper.handleHit(world, x, y, z, entity, immediatesourceentity, true, 3.0, 20.0F, 4.0F, 60, 2.0, 0.2, 0.3, 0);
    }
}
