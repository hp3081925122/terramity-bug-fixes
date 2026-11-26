package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import java.util.List;
import net.mcreator.terramity.procedures.DimensionalPoofPoofProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 DimensionalPoofPoofProcedure 致命漏洞与性能问题：
 * 1. 修复 (!(e instanceof ServerPlayer) || !(e instanceof Player)) 逻辑恒真漏洞，严格禁止抹除任何玩家；
 * 2. 保护已命名生物、已驯服宠物、村民/流浪商人、盔甲架与 #forge:bosses 标签实体；
 * 3. 将 60+ 次重复射线裁剪与实体流排序替换为单次方块阻挡射线 + 找到首个合法目标即跳出。
 */
@Mixin(value = DimensionalPoofPoofProcedure.class, remap = false)
public abstract class DimensionalPoofFixMixin {
    private static final TagKey<EntityType<?>> BOSSES_TAG = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("forge", "bosses"));
    private static final ResourceLocation BOUNCE_SOUND = new ResourceLocation("terramity", "galebounce");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeDimensionalPoof(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 start = entity.getEyePosition(1.0F);
        Vec3 look = entity.getViewVector(1.0F);
        HitResult blockHit = serverLevel.clip(new ClipContext(start, start.add(look.scale(6.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        double maxDist = blockHit.getType() == HitResult.Type.MISS ? 6.0 : start.distanceTo(blockHit.getLocation());

        LivingEntity target = null;
        for (double dist = 0.5; dist <= maxDist; dist += 1.0) {
            Vec3 p = start.add(look.scale(dist));
            List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(
                    LivingEntity.class,
                    new AABB(p, p).inflate(0.75),
                    e -> e != entity && e.isAlive()
            );
            if (!candidates.isEmpty()) {
                LivingEntity closest = candidates.get(0);
                double bestSq = closest.distanceToSqr(p);
                for (int i = 1; i < candidates.size(); i++) {
                    LivingEntity cand = candidates.get(i);
                    double dsq = cand.distanceToSqr(p);
                    if (dsq < bestSq) {
                        bestSq = dsq;
                        closest = cand;
                    }
                }
                target = closest;
                break;
            }
        }
        if (target == null) {
            return;
        }
        // 严格禁止抹除玩家、高血量/Boss、命名生物、已驯服宠物、村民与盔甲架
        if (target instanceof Player
                || target.getMaxHealth() > 40.0F
                || target.hasCustomName()
                || target instanceof AbstractVillager
                || target instanceof ArmorStand
                || (target instanceof TamableAnimal tame && tame.isTame())
                || target.getType().is(BOSSES_TAG)) {
            return;
        }
        double tx = target.getX();
        double ty = target.getY();
        double tz = target.getZ();
        target.discard();
        TmWave3Helper.playSoundServer(serverLevel, entity.getX(), entity.getY(), entity.getZ(), BOUNCE_SOUND, SoundSource.NEUTRAL, 0.35F, 1.0F);
        serverLevel.sendParticles(ParticleTypes.POOF, tx, ty + 1.0, tz, 30, 0.0, 0.0, 0.0, 0.1);
    }
}
