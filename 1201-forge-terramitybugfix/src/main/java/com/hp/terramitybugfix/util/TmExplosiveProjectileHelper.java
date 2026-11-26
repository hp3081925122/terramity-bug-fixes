package com.hp.terramitybugfix.util;

import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 统一处理陨石与火箭弹（含安全版）命中方块逻辑：
 * 1. 当发射者 entity 为 null 时仍可正常引爆并销毁弹射物，避免卡死残留在世界；
 * 2. 破坏方块前检查 ALLOW_TERRAMITY_EXPLOSIVES 与 mobGriefing，并保护不可破坏方块与容器方块实体。
 */
public final class TmExplosiveProjectileHelper {
    private TmExplosiveProjectileHelper() {
    }

    public static void handleHit(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity owner,
            Entity projectile,
            boolean delayedOneTick,
            double damageRadius,
            float damageAmount,
            float soundVolume,
            int smokeCount,
            double smokeSpreadXZ,
            double smokeSpeedMin,
            double smokeSpeedMax,
            int blockBreakRadius
    ) {
        if (world == null || projectile == null) {
            return;
        }
        Runnable action = () -> detonate(
                world, x, y, z, owner, projectile,
                damageRadius, damageAmount, soundVolume,
                smokeCount, smokeSpreadXZ, smokeSpeedMin, smokeSpeedMax,
                blockBreakRadius
        );
        if (delayedOneTick && !world.isClientSide()) {
            TerramityMod.queueServerWork(1, action);
        } else {
            action.run();
        }
    }

    private static void detonate(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity owner,
            Entity projectile,
            double damageRadius,
            float damageAmount,
            float soundVolume,
            int smokeCount,
            double smokeSpreadXZ,
            double smokeSpeedMin,
            double smokeSpeedMax,
            int blockBreakRadius
    ) {
        if (!projectile.level().isClientSide() && !projectile.isRemoved()) {
            projectile.discard();
        }

        Vec3 center = new Vec3(x, y, z);
        var holder = world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.PLAYER_EXPLOSION);
        DamageSource source = owner != null ? new DamageSource(holder, owner) : new DamageSource(holder, projectile);
        for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(damageRadius))) {
            if (target.isAlive()) {
                target.hurt(source, damageAmount);
            }
        }

        if (!world.isClientSide() && world instanceof Level level) {
            SoundEvent explodeSound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.generic.explode"));
            if (explodeSound != null) {
                level.playSound(null, BlockPos.containing(x, y, z), explodeSound, SoundSource.NEUTRAL, soundVolume, 1.0F);
            }
        }

        if (world instanceof ServerLevel serverLevel) {
            RandomSource rand = serverLevel.getRandom();
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 35, 2.5, 2.5, 2.5, 0.0);
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 50, 0.0, 0.0, 0.0, Mth.nextDouble(rand, 0.15, 0.25));
            serverLevel.sendParticles(
                    TerramityModParticleTypes.BOMB_SMOKE.get(),
                    x, y + Mth.nextDouble(rand, -3.0, 3.0), z,
                    smokeCount, smokeSpreadXZ, 1.0, smokeSpreadXZ, Mth.nextDouble(rand, smokeSpeedMin, smokeSpeedMax)
            );
            serverLevel.sendParticles(
                    TerramityModParticleTypes.BOMB_SMOKE_DARK.get(),
                    x, y + Mth.nextDouble(rand, -3.0, 3.0), z,
                    smokeCount, smokeSpreadXZ, 1.0, smokeSpreadXZ, Mth.nextDouble(rand, smokeSpeedMin, smokeSpeedMax)
            );
        }

        if (blockBreakRadius > 0 && !world.isClientSide() && TmBugfixHelpers.canTerramityExplosiveBreakBlocks(world)) {
            RandomSource rand = world.getRandom();
            double rSq = (double) blockBreakRadius * blockBreakRadius;
            for (int dy = -blockBreakRadius; dy <= blockBreakRadius; dy++) {
                for (int dx = -blockBreakRadius; dx <= blockBreakRadius; dx++) {
                    for (int dz = -blockBreakRadius; dz <= blockBreakRadius; dz++) {
                        if ((dx * dx + dy * dy + dz * dz) / rSq <= 1.0) {
                            BlockPos pos = BlockPos.containing(x + dx, y + dy, z + dz);
                            BlockState state = world.getBlockState(pos);
                            if (TmBugfixHelpers.canExplosiveBreakBlock(world, pos, state)) {
                                world.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                                if (rand.nextDouble() < 0.05) {
                                    world.levelEvent(2001, pos, Block.getId(state));
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
