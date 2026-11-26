package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.List;
import net.mcreator.terramity.procedures.ConductiteScouterHelmetTickEventProcedure;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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
 * 优化 ConductiteScouterHelmetTickEventProcedure：
 * 1. 彻底消除每 tick 向头盔写入 NBT("timer") 导致的 20Hz 装备栏脏包与渲染抖动；
 * 2. 将 192 次重复方块射线检测替换为单次方块阻挡射线 + 沿光线步进至首个命中活体即提前终止；
 * 3. 本地化 ActionBar 血量文本。
 */
@Mixin(value = ConductiteScouterHelmetTickEventProcedure.class, remap = false)
public abstract class ConductiteScouterOptimizeMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$optimizeScouter(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof Player player) || !(world instanceof Level level) || level.isClientSide()) {
            return;
        }
        if ((player.tickCount % 10) != 0) {
            return;
        }
        Vec3 start = player.getEyePosition(1.0F);
        Vec3 look = player.getViewVector(1.0F);
        Vec3 maxEnd = start.add(look.scale(64.0));
        HitResult blockHit = level.clip(new ClipContext(start, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDist = blockHit.getType() == HitResult.Type.MISS ? 64.0 : start.distanceTo(blockHit.getLocation());

        LivingEntity found = null;
        for (double d = 1.0; d <= maxDist; d += 1.0) {
            Vec3 p = start.add(look.scale(d));
            List<LivingEntity> candidates = level.getEntitiesOfClass(
                    LivingEntity.class,
                    new AABB(p, p).inflate(0.75),
                    e -> e != player && e.isAlive()
            );
            if (!candidates.isEmpty()) {
                double bestDistSq = Double.MAX_VALUE;
                for (LivingEntity cand : candidates) {
                    double dsq = cand.distanceToSqr(p);
                    if (dsq < bestDistSq) {
                        bestDistSq = dsq;
                        found = cand;
                    }
                }
                break;
            }
        }
        if (found != null) {
            Component msg = TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixLocalization)
                    ? Component.translatable("message.terramitybugfix.scouter_health", found.getDisplayName(), Math.round(found.getHealth()), Math.round(found.getMaxHealth()))
                    : Component.literal("§e" + found.getDisplayName().getString() + "'s Health: " + Math.round(found.getHealth()) + " / " + Math.round(found.getMaxHealth()));
            player.displayClientMessage(msg, true);
        }
    }
}
