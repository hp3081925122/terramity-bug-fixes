package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmExplosiveProjectileHelper;
import net.mcreator.terramity.procedures.MeteorProjectileHitsBlockProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复陨石弹射物命中方块：支持无主弹射物正常引爆销毁，并尊重爆炸游戏规则与容器/不可破坏方块保护。
 */
@Mixin(value = MeteorProjectileHitsBlockProcedure.class, remap = false)
public abstract class MeteorHitFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeMeteorHit(
            LevelAccessor world, double x, double y, double z, Entity entity, Entity immediatesourceentity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosiveProjectileNullOwner)) {
            return;
        }
        ci.cancel();
        TmExplosiveProjectileHelper.handleHit(world, x, y, z, entity, immediatesourceentity, true, 3.0, 20.0F, 4.0F, 60, 2.0, 0.2, 0.3, 7);
    }
}
