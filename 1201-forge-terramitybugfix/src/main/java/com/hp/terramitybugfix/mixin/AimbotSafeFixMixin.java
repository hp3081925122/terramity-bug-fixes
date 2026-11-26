package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import java.util.List;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.AimbotActiveTickConditionProcedure;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 修复自动瞄准效果（AimbotActiveTickConditionProcedure）：
 * 1. 过滤旁观者、隐身目标、盔甲架与已驯服友方宠物，且改单遍最近查找替代 Stream 排序；
 * 2. 摘下眼镜时通过延迟队列移除效果，消除 CME。
 */
@Mixin(value = AimbotActiveTickConditionProcedure.class, remap = false)
public abstract class AimbotSafeFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeAimbotTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity lv) || world == null) {
            return;
        }
        if (!CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.CYBER_GLASSES.get(), lv).isPresent()) {
            TmEffectFixHelper.deferRemoveEffect(lv, TerramityModMobEffects.AIMBOT.get());
            return;
        }
        // 避免联机双端抢夺视角：客户端只调本地玩家视角，非玩家实体由服务端控制
        if (lv instanceof net.minecraft.world.entity.player.Player && !world.isClientSide()) {
            return;
        }

        Vec3 center = new Vec3(x, y, z);
        List<LivingEntity> candidates = world.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(center, center).inflate(7.0),
                e -> e != lv
                        && e.isAlive()
                        && !e.isSpectator()
                        && !e.isInvisible()
                        && !(e instanceof ArmorStand)
                        && !(e instanceof TamableAnimal tame && tame.isTame() && tame.isOwnedBy(lv))
        );
        LivingEntity best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            double d = candidate.distanceToSqr(center);
            if (d < bestDistSq) {
                bestDistSq = d;
                best = candidate;
            }
        }
        if (best != null) {
            lv.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(best.getX(), best.getY() + best.getEyeHeight() - 0.1, best.getZ()));
        }
    }
}
