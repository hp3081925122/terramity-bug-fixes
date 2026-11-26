package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.mcreator.terramity.configuration.TerramityBossHealthConfigConfiguration;
import net.mcreator.terramity.entity.FinalKamehamehaEntity;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.FinalKamehamehaOnEntityTickUpdateProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 FinalKamehamehaOnEntityTickUpdateProcedure 三处缺陷：
 * 1. 修复结束分支错误判断 instanceof SnifferKamehamehaEntity 导致光束结束动画（ray_end）永远不播放；
 * 2. 对每次射线遍历增加 LivingEntity 命中去重，防止同一目标被相邻采样箱体重复秒杀；
 * 3. 末端爆炸同时尊重 Terramity MOB_GRIEFING 配置与原版 mobGriefing 游戏规则。
 */
@Mixin(value = FinalKamehamehaOnEntityTickUpdateProcedure.class, remap = false)
public abstract class FinalKamehamehaTickFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$fixFinalKamehamehaTick(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof FinalKamehamehaEntity beam) || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        Entity owner = null;
        String ownerStr = beam.getPersistentData().getString("owner");
        if (!ownerStr.isEmpty()) {
            try {
                owner = serverLevel.getEntity(UUID.fromString(ownerStr));
            } catch (IllegalArgumentException ignored) {
                owner = null;
            }
        }

        Vec3 look = beam.getLookAngle();
        double count = 0.0;
        while (count <= 150.0) {
            count++;
            BlockPos bp = BlockPos.containing(x + look.x * count, y + look.y * count, z + look.z * count);
            if (!serverLevel.isEmptyBlock(bp) && !(serverLevel.getBlockState(bp).getBlock() instanceof LiquidBlock)) {
                break;
            }
        }

        if (owner != null) {
            if (!owner.isAlive() && !beam.getPersistentData().getBoolean("turnOff")) {
                beam.getPersistentData().putBoolean("turnOff", true);
                beam.getPersistentData().putDouble("maxLifeTime", beam.getPersistentData().getDouble("lifeTime") - 1.0);
            }
            if (Boolean.TRUE.equals(beam.getEntityData().get(FinalKamehamehaEntity.DATA_shouldSynchroRot))) {
                beam.getEntityData().set(FinalKamehamehaEntity.DATA_yaw, (int) owner.getYRot());
                beam.getEntityData().set(FinalKamehamehaEntity.DATA_pitch, (int) owner.getXRot());
                BlockPos clipPos = owner.level().clip(new ClipContext(
                        owner.getEyePosition(1.0F),
                        owner.getEyePosition(1.0F).add(owner.getViewVector(1.0F).scale(3.0)),
                        ClipContext.Block.OUTLINE,
                        ClipContext.Fluid.NONE,
                        owner
                )).getBlockPos();
                Vec3 om = owner.getDeltaMovement();
                beam.teleportTo(clipPos.getX() + om.x, owner.getY() + om.y + owner.getBbWidth(), clipPos.getZ() + om.z);
            }
        }

        double distance = new Vec3(x, y, z).distanceTo(new Vec3(x + look.x * count, y + look.y * count, z + look.z * count));
        beam.getEntityData().set(FinalKamehamehaEntity.DATA_laser_length, (int) ((distance + 1.0) * 10.0));

        if (beam.tickCount % 3 == 0) {
            double lifeTime = beam.getPersistentData().getDouble("lifeTime") + 1.0;
            beam.getPersistentData().putDouble("lifeTime", lifeTime);
            double maxLife = beam.getPersistentData().getDouble("maxLifeTime");
            if (lifeTime > 1.0) {
                if (lifeTime < maxLife) {
                    double beamLen = beam.getEntityData().get(FinalKamehamehaEntity.DATA_laser_length) / 10.0;
                    double curDist = 0.0;
                    double rayx = x;
                    double rayy = y + 2.0;
                    double rayz = z;
                    Set<Integer> hitIds = new HashSet<>();
                    DamageSource ds = owner != null
                            ? new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.EXPLOSION), beam, owner)
                            : new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.EXPLOSION));
                    RandomSource rand = RandomSource.create();

                    while (curDist <= beamLen) {
                        curDist++;
                        rayx = x + look.x * curDist;
                        rayy = y + 2.0 + look.y * curDist;
                        rayz = z + look.z * curDist;
                        if (((int) curDist) % 4 == 0) {
                            Vec3 sample = new Vec3(rayx, rayy - 2.0, rayz);
                            for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(sample, sample).inflate(4.0))) {
                                if (target == beam || target == owner || !target.isAlive()) {
                                    continue;
                                }
                                if (hitIds.add(target.getId())) {
                                    target.invulnerableTime = 0;
                                    target.hurt(ds, 32.0F);
                                }
                            }
                        }
                        if (((int) curDist) % 2 == 0) {
                            serverLevel.sendParticles(TerramityModParticleTypes.KAMEHAMEHA_PARTICLE.get(), rayx, rayy - 2.0, rayz, 4, 0.0, 0.0, 0.0, Mth.nextDouble(rand, 0.1, 0.25));
                        }
                    }

                    double endX = rayx + look.x * 2.0;
                    double endY = rayy + look.y * 2.0;
                    double endZ = rayz + look.z * 2.0;
                    serverLevel.sendParticles(TerramityModParticleTypes.BLUE_ENERGY_SMOKE.get(), endX, endY, endZ, 3, 1.0, 1.0, 1.0, Mth.nextDouble(rand, 0.1, 0.25));

                    boolean allowGrief = Boolean.TRUE.equals(TerramityBossHealthConfigConfiguration.MOB_GRIEFING.get())
                            && serverLevel.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
                    if (allowGrief) {
                        serverLevel.explode(owner != null ? owner : beam, ds, null, endX, endY, endZ, 5.0F, false, Level.ExplosionInteraction.MOB);
                    }
                } else {
                    beam.setAnimation("ray_end");
                    if (lifeTime > maxLife + 2.0) {
                        beam.discard();
                    }
                }
            }
        }
    }
}
