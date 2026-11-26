package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.PhantomAmuletEquippedTickProcedure;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化 PhantomAmuletEquippedTickProcedure：服务端 4 tick 节流并限定 LivingEntity 查询，移除无意义流排序。
 */
@Mixin(value = PhantomAmuletEquippedTickProcedure.class, remap = false)
public abstract class PhantomAmuletOptimizeMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$throttledPhantomScan(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide() || (entity.tickCount % 4) != 0) {
            return;
        }
        Vec3 center = new Vec3(x, y, z);
        for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(15.0))) {
            if (target != entity) {
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 6, 0, true, true));
            }
        }
    }
}
