package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.entity.MicroBlackHoleEntity;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.MicroBlackHoleOnEntityTickUpdateProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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
 * 重写微型黑洞每 tick 逻辑（MicroBlackHoleOnEntityTickUpdateProcedure）：
 * 消除每 4 tick 对球内每个实体方块执行 /summon 命令导致的极端卡顿、修复向外抛飞符号错误、倒置随机区间、物品合并与保护容器/不可破坏方块。
 */
@Mixin(value = MicroBlackHoleOnEntityTickUpdateProcedure.class, remap = false)
public abstract class MicroBlackHoleTickFixMixin {
    private static final ResourceKey<DamageType> ENERGY_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("terramity", "energy"));
    private static final ResourceLocation SOUND_HEXED = new ResourceLocation("terramity", "hexed");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeMicroBlackHoleTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (entity == null) {
            return;
        }
        double timer = entity.getPersistentData().getDouble("timer") + 1.0;
        entity.getPersistentData().putDouble("timer", timer);

        if (timer > 40.0 && timer < 400.0 && world.isClientSide() && world instanceof Level clientLevel) {
            RandomSource rand = clientLevel.random;
            for (int i = 0; i < 4; i++) {
                double vy = rand.nextBoolean() ? Mth.nextInt(rand, 2, 3) : Mth.nextInt(rand, -3, -2);
                clientLevel.addParticle(
                        ParticleTypes.SQUID_INK,
                        entity.getX(), entity.getY() + 1.0, entity.getZ(),
                        Mth.nextDouble(rand, -0.1, 0.1), vy, Mth.nextDouble(rand, -0.1, 0.1)
                );
            }
        }

        if (world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        if (timer % 10.0 == 0.0 && timer < 400.0) {
            Vec3 core = new Vec3(x, y - 1.0, z);
            DamageSource src = new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ENERGY_DAMAGE));
            for (Entity target : serverLevel.getEntitiesOfClass(Entity.class, new AABB(core, core).inflate(1.5))) {
                if (target == entity || target.isRemoved()) {
                    continue;
                }
                if (target instanceof ItemEntity itemEnt) {
                    ItemStack st = itemEnt.getItem();
                    if (!st.isEmpty() && st.is(TerramityModItems.EMPTY_ESSENCE.get())) {
                        int count = st.getCount();
                        st.setCount(0);
                        itemEnt.discard();
                        TmWave2Helper.spawnMergedItemStack(serverLevel, x, y, z, new ItemStack(TerramityModItems.CRACKED_MICROCOSM.get()), count, 10);
                        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_HEXED);
                        if (sound != null) {
                            serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.BLOCKS, 4.0F, (float) Mth.nextDouble(serverLevel.random, 0.9, 1.1));
                        }
                    }
                } else if (target instanceof LivingEntity living && !(living instanceof MicroBlackHoleEntity)) {
                    living.hurt(src, 2000.0F);
                } else if (target instanceof FallingBlockEntity) {
                    target.discard();
                }
            }
        }

        if (timer % 2.0 == 0.0 && timer < 400.0) {
            Vec3 center = new Vec3(x, y, z);
            double pullRadius = (3.0 + timer / 30.0) / 2.0;
            double strongThresholdSq = Math.pow(3.0 + timer / 60.0, 2.0);
            for (Entity target : serverLevel.getEntitiesOfClass(Entity.class, new AABB(center, center).inflate(pullRadius))) {
                if (target == entity || target.isRemoved() || (target instanceof Player p && p.isSpectator())) {
                    continue;
                }
                double div = target.distanceToSqr(entity) > strongThresholdSq ? 6.0 : 12.0;
                target.setDeltaMovement(new Vec3(
                        (entity.getX() - target.getX()) / div,
                        (entity.getY() - target.getY()) / div,
                        (entity.getZ() - target.getZ()) / div
                ));
                target.hurtMarked = true;
            }
        }

        if (timer % 4.0 == 0.0 && timer < 400.0 && timer > 0.0 && TmBugfixHelpers.canTerramityExplosiveBreakBlocks(serverLevel)) {
            int radius = Math.max(1, (int) (3.0 + timer / 50.0) - 1);
            int rSq = radius * radius;
            int bx = (int) Math.floor(x);
            int by = (int) Math.floor(y);
            int bz = (int) Math.floor(z);
            int minY = Math.max(serverLevel.getMinBuildHeight(), by - radius);
            int maxY = Math.min(serverLevel.getMaxBuildHeight() - 1, by + radius);
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            int visualBudget = 12;

            for (int cy = minY; cy <= maxY; cy++) {
                int dy = cy - by;
                int dySq = dy * dy;
                for (int dx = -radius; dx <= radius; dx++) {
                    int xySq = dx * dx + dySq;
                    if (xySq > rSq) {
                        continue;
                    }
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (xySq + dz * dz > rSq) {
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
                        if (visualBudget > 0 && state.isSolid()) {
                            Vec3 pull = new Vec3(
                                    (entity.getX() - (cursor.getX() + 0.5)) / 12.0,
                                    (entity.getY() - (cursor.getY() + 0.5)) / 12.0,
                                    (entity.getZ() - (cursor.getZ() + 0.5)) / 12.0
                            );
                            TmWave2Helper.spawnSafeFallingBlock(serverLevel, cursor.getX() + 0.5, cursor.getY(), cursor.getZ() + 0.5, state, pull, true);
                            visualBudget--;
                        }
                        serverLevel.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }

        if (timer >= 420.0) {
            entity.discard();
        }
    }
}
