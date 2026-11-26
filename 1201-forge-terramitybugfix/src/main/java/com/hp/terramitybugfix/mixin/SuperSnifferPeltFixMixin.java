package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import java.util.List;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.AgilityRingMathProcedure;
import net.mcreator.terramity.procedures.SuperSnifferPeltProcProcedure;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
 * 优化并修复 SuperSnifferPeltProcProcedure：
 * 1. 原代码 200 次外层循环中 break 仅跳出内层循环，且每次迭代执行 6 次方块光线裁剪（单次按键最高 1200 次 clip！）；
 * 2. 改为先做 1 次方块射线裁剪确定最大距离，沿光线步进找到首个 LivingEntity 立即跳出并瞬移到其背后，同时补充 hurtMarked 同步。
 */
@Mixin(value = SuperSnifferPeltProcProcedure.class, remap = false)
public abstract class SuperSnifferPeltFixMixin {
    private static final ResourceLocation WARP_SOUND = new ResourceLocation("terramity", "super_sniffer_warp");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$fastSnifferPeltWarp(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity lv) || !(world instanceof Level level) || level.isClientSide()) {
            return;
        }
        Vec3 start = lv.getEyePosition(1.0F);
        Vec3 look = lv.getViewVector(1.0F);
        Vec3 maxEnd = start.add(look.scale(200.0));
        HitResult blockHit = level.clip(new ClipContext(start, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, lv));
        double maxDist = blockHit.getType() == HitResult.Type.MISS ? 200.0 : start.distanceTo(blockHit.getLocation());

        LivingEntity target = null;
        double squareSize = 1.5;
        for (double dist = 1.0; dist <= maxDist; dist += 1.0) {
            squareSize += 0.05;
            Vec3 center = start.add(look.scale(dist));
            double half = Math.min(squareSize / 2.0, 5.0);
            List<LivingEntity> list = level.getEntitiesOfClass(
                    LivingEntity.class,
                    new AABB(center, center).inflate(half),
                    e -> e != lv && e.isAlive()
            );
            if (!list.isEmpty()) {
                LivingEntity closest = list.get(0);
                double bestSq = closest.distanceToSqr(center);
                for (int i = 1; i < list.size(); i++) {
                    LivingEntity cand = list.get(i);
                    double dsq = cand.distanceToSqr(center);
                    if (dsq < bestSq) {
                        bestSq = dsq;
                        closest = cand;
                    }
                }
                target = closest;
                break;
            }
        }

        if (target != null) {
            Vec3 tEye = target.getEyePosition(1.0F);
            Vec3 tBack = tEye.add(target.getViewVector(1.0F).scale(-3.0));
            BlockPos destBlock = target.level().clip(new ClipContext(tEye, tBack, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, target)).getBlockPos();
            double destX = destBlock.getX() + 0.5;
            double destY = target.getY();
            double destZ = destBlock.getZ() + 0.5;

            lv.resetFallDistance();
            lv.setDeltaMovement(Vec3.ZERO);
            lv.hurtMarked = true;
            lv.teleportTo(destX, destY, destZ);
            if (lv instanceof ServerPlayer sp) {
                sp.connection.teleport(destX, destY, destZ, lv.getYRot(), lv.getXRot());
            }
            lv.lookAt(EntityAnchorArgument.Anchor.EYES, target.position());
            lv.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12, 0, false, false));
            TmWave3Helper.playSoundServer(level, lv.getX(), lv.getY(), lv.getZ(), WARP_SOUND, SoundSource.PLAYERS, 2.0F, 1.0F);
            int cd = Math.max(1, (int) (200.0 * AgilityRingMathProcedure.execute(lv)));
            lv.addEffect(new MobEffectInstance(TerramityModMobEffects.DASH_COOLDOWN.get(), cd, 0));
        } else {
            int cd = Math.max(1, (int) (40.0 * AgilityRingMathProcedure.execute(lv)));
            lv.addEffect(new MobEffectInstance(TerramityModMobEffects.DASH_COOLDOWN.get(), cd, 0));
        }
    }
}
