package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave2Helper;
import java.util.UUID;
import net.mcreator.terramity.configuration.TerramityBossHealthConfigConfiguration;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.SpiritBombOnEntityTickUpdateProcedure;
import net.mcreator.terramity.procedures.SpiritBombParticlesProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 彻底重写元气弹每 tick 逻辑（SpiritBombOnEntityTickUpdateProcedure）：
 * 1. 将原本嵌在 31x31x31（14,137 次）体素循环内的 getEntitiesOfClass 查询外提为单次球域查询，性能提升上万倍；
 * 2. 每波（每 4 tick）每个存活生物仅受一次 30 伤害（消除原版同一目标一帧被清零 invulnerableTime 连打数百次瞬秒漏洞）；
 * 3. 破坏地形严格保护空气、不可破坏方块、容器与凋灵/龙免疫方块，并尊重原版 mobGriefing 规则。
 */
@Mixin(value = SpiritBombOnEntityTickUpdateProcedure.class, remap = false)
public abstract class SpiritBombFixMixin {
    private static final ResourceKey<DamageType> ENERGY_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("terramity", "energy"));
    private static final ResourceLocation SOUND_EXPLODE = new ResourceLocation("minecraft", "entity.generic.explode");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$optimizedSpiritBomb(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        Entity owner = null;
        String ownerStr = entity.getPersistentData().getString("owner");
        if (!ownerStr.isEmpty()) {
            try {
                owner = serverLevel.getEntity(UUID.fromString(ownerStr));
            } catch (IllegalArgumentException ignored) {
            }
        }

        if (entity.tickCount < 120) {
            SpiritBombParticlesProcedure.execute(serverLevel, entity);
        }

        if (owner != null) {
            if (entity.tickCount == 140) {
                entity.setNoGravity(false);
                Vec3 look = owner.getLookAngle();
                entity.setDeltaMovement(new Vec3(look.x * 2.0, look.y * 0.8, look.z * 2.0));
                entity.hurtMarked = true;
            }

            if (entity.tickCount >= 140 && entity.tickCount % 4 == 0) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_EXPLODE);
                if (sound != null) {
                    serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.NEUTRAL, 3.0F, 1.0F);
                }

                // 单次球形范围查询替代原版 14,137 次嵌套实体搜索
                final int radius = 15;
                final double radiusSq = (double) radius * radius;
                Vec3 center = new Vec3(x, y, z);
                DamageSource src = new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ENERGY_DAMAGE));
                for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius + 0.5), LivingEntity::isAlive)) {
                    if (target != entity && target != owner && target.distanceToSqr(center) <= radiusSq + 1.0) {
                        target.invulnerableTime = 0;
                        target.hurt(src, 30.0F);
                    }
                }

                boolean canBreak = Boolean.TRUE.equals(TerramityBossHealthConfigConfiguration.MOB_GRIEFING.get())
                        && serverLevel.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
                if (canBreak) {
                    BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
                    int bx = (int) Math.floor(x);
                    int by = (int) Math.floor(y);
                    int bz = (int) Math.floor(z);
                    int minY = Math.max(serverLevel.getMinBuildHeight(), by - radius);
                    int maxY = Math.min(serverLevel.getMaxBuildHeight() - 1, by + radius);
                    for (int cy = minY; cy <= maxY; cy++) {
                        int dy = cy - by;
                        int dySq = dy * dy;
                        for (int dx = -radius; dx <= radius; dx++) {
                            int xySq = dx * dx + dySq;
                            if (xySq > radius * radius) {
                                continue;
                            }
                            for (int dz = -radius; dz <= radius; dz++) {
                                if (xySq + dz * dz > radius * radius) {
                                    continue;
                                }
                                cursor.set(bx + dx, cy, bz + dz);
                                if (!serverLevel.isLoaded(cursor)) {
                                    continue;
                                }
                                BlockState state = serverLevel.getBlockState(cursor);
                                if (TmWave2Helper.isProtectedFromMassDestruction(serverLevel, cursor, state)) {
                                    continue;
                                }
                                float hardness = state.getDestroySpeed(serverLevel, cursor);
                                if (hardness >= 0.0F && hardness <= 8.0F) {
                                    serverLevel.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                                }
                            }
                        }
                    }
                }
            }
        }

        if (entity.tickCount >= 180) {
            serverLevel.sendParticles(TerramityModParticleTypes.BLUE_ENERGY_SMOKE.get(), x, y, z, 500, 7.0, 7.0, 7.0, 0.5);
            entity.discard();
        }
    }
}
