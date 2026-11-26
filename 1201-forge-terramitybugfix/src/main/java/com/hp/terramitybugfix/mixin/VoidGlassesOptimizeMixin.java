package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.List;
import net.mcreator.terramity.procedures.VoidGlassesWhileBaubleIsEquippedTickProcedure;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化 VoidGlassesWhileBaubleIsEquippedTickProcedure：
 * 消除每 tick 向饰品写入 NBT("timer") 的 20Hz 同步开销，并将 192 次方块射线裁剪合并为单次射线检测。
 */
@Mixin(value = VoidGlassesWhileBaubleIsEquippedTickProcedure.class, remap = false)
public abstract class VoidGlassesOptimizeMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$optimizeVoidGlasses(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || !(world instanceof Level level) || level.isClientSide()) {
            return;
        }
        if ((entity.tickCount % 8) != 0) {
            return;
        }
        Vec3 start = entity.getEyePosition(1.0F);
        Vec3 look = entity.getViewVector(1.0F);
        Vec3 maxEnd = start.add(look.scale(64.0));
        HitResult blockHit = level.clip(new ClipContext(start, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        double maxDist = blockHit.getType() == HitResult.Type.MISS ? 64.0 : start.distanceTo(blockHit.getLocation());

        for (double d = 1.0; d <= maxDist; d += 1.0) {
            Vec3 p = start.add(look.scale(d));
            List<LivingEntity> candidates = level.getEntitiesOfClass(
                    LivingEntity.class,
                    new AABB(p, p).inflate(0.75),
                    e -> e != entity && e.isAlive()
            );
            if (!candidates.isEmpty()) {
                LivingEntity closest = candidates.get(0);
                double bestDistSq = closest.distanceToSqr(p);
                for (int i = 1; i < candidates.size(); i++) {
                    LivingEntity cand = candidates.get(i);
                    double dsq = cand.distanceToSqr(p);
                    if (dsq < bestDistSq) {
                        bestDistSq = dsq;
                        closest = cand;
                    }
                }
                closest.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, false));
                return;
            }
        }
    }
}
