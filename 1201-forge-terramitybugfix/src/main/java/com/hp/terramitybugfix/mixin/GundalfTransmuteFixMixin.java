package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.WaveEffect;
import net.mcreator.terramity.entity.BombFlowerGundalfEntity;
import net.mcreator.terramity.entity.GundalfEntity;
import net.mcreator.terramity.init.TerramityModEntities;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.GundalfLasersProcedure;
import net.mcreator.terramity.procedures.GundalfTransmuteProcedure;
import net.mcreator.terramity.procedures.TransmutateBlackstoneProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化甘道夫转化大招（GundalfTransmuteProcedure）：
 * 1. 使用单个 MutableBlockPos 与缓存 TagKey 快速扫描，跳过未加载区块、空气与非 transmutable 方块（原版 63,175 次每次分配新 BlockPos 与 TagKey）；
 * 2. 为所有嵌套延迟发射炸弹花回调补齐 Boss 存活校验，防止甘道夫死后仍继续抛射炸弹。
 */
@Mixin(value = GundalfTransmuteProcedure.class, remap = false)
public abstract class GundalfTransmuteFixMixin {
    private static final TagKey<Block> TRANSMUTABLE_TAG = BlockTags.create(new ResourceLocation("terramity", "transmutable"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$optimizedGundalfTransmute(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(TerramityModMobEffects.ENTITY_ATTACKING.get(), 160, 10000, false, false));
        }
        playSound(serverLevel, BlockPos.containing(x, y, z), "minecraft:entity.ravager.stunned", 4.0F, 1.2F);

        TerramityMod.queueServerWork(22, () -> {
            if (!isAliveBoss(entity)) {
                return;
            }
            entity.setNoGravity(true);
            entity.setDeltaMovement(new Vec3(0.0, 1.0, 0.0));
            playSound(serverLevel, entity.blockPosition(), "minecraft:entity.goat.long_jump", 3.0F, 0.7F);
            WaveEffect.createShockwave(serverLevel, new BlockPos((int) x, (int) y - 1, (int) z), 8, 20);
        });

        TerramityMod.queueServerWork(42, () -> {
            if (!isAliveBoss(entity)) {
                return;
            }
            if (entity instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 130, 0, true, false));
            }
            entity.setDeltaMovement(Vec3.ZERO);
        });

        TerramityMod.queueServerWork(44, () -> {
            if (isAliveBoss(entity)) {
                playSound(serverLevel, entity.blockPosition(), "minecraft:entity.ravager.roar", 5.0F, 1.4F);
            }
        });

        TerramityMod.queueServerWork(56, () -> {
            if (!isAliveBoss(entity)) {
                return;
            }
            int bx = (int) Math.floor(x);
            int by = (int) Math.floor(y);
            int bz = (int) Math.floor(z);
            int minY = Math.max(serverLevel.getMinBuildHeight(), by - 3);
            int maxY = Math.min(serverLevel.getMaxBuildHeight() - 1, by + 3);
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int dx = -47; dx <= 47; dx++) {
                int cx = bx + dx;
                for (int dz = -47; dz <= 47; dz++) {
                    int cz = bz + dz;
                    if (!serverLevel.hasChunk(cx >> 4, cz >> 4)) {
                        continue;
                    }
                    for (int cy = minY; cy <= maxY; cy++) {
                        cursor.set(cx, cy, cz);
                        BlockState st = serverLevel.getBlockState(cursor);
                        if (!st.isAir() && st.is(TRANSMUTABLE_TAG)) {
                            TransmutateBlackstoneProcedure.execute(serverLevel, cx, cy, cz);
                        }
                    }
                }
            }

            Vec3 center = new Vec3(x, y, z);
            for (Player player : serverLevel.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(24.0), LivingEntity::isAlive)) {
                player.addEffect(new MobEffectInstance(TerramityModMobEffects.TREMBLING.get(), 30, 0, true, false));
            }
            playSound(serverLevel, entity.blockPosition(), "terramity:hexed_super", 7.0F, 1.0F);
        });

        TerramityMod.queueServerWork(70, () -> {
            if (isAliveBoss(entity)) {
                GundalfLasersProcedure.execute(serverLevel, entity);
            }
        });

        TerramityMod.queueServerWork(75, () -> {
            if (isAliveBoss(entity)) {
                playSound(serverLevel, entity.blockPosition(), "terramity:clap", 7.0F, 0.8F);
            }
        });

        TerramityMod.queueServerWork(83, () -> {
            if (isAliveBoss(entity)) {
                entity.setNoGravity(false);
            }
        });

        TerramityMod.queueServerWork(108, () -> fireBombVolley(serverLevel, entity));
        TerramityMod.queueServerWork(115, () -> fireBombVolley(serverLevel, entity));
        TerramityMod.queueServerWork(140, () -> fireBombVolley(serverLevel, entity));
        TerramityMod.queueServerWork(147, () -> fireBombVolley(serverLevel, entity));

        TerramityMod.queueServerWork(165, () -> {
            if (!isAliveBoss(entity)) {
                return;
            }
            playSound(serverLevel, entity.blockPosition(), "terramity:thud", 7.0F, 0.8F);
            playSound(serverLevel, entity.blockPosition(), "minecraft:entity.ravager.attack", 7.0F, 1.2F);
        });

        TerramityMod.queueServerWork(190, () -> {
            if (isAliveBoss(entity) && entity instanceof GundalfEntity gundalf) {
                gundalf.getEntityData().set(GundalfEntity.DATA_timer, 0);
            }
        });
    }

    private static void fireBombVolley(ServerLevel level, Entity entity) {
        if (!isAliveBoss(entity)) {
            return;
        }
        Vec3 look = entity.getLookAngle();
        for (int i = 0; i < 6; i++) {
            BombFlowerGundalfEntity proj = new BombFlowerGundalfEntity(TerramityModEntities.BOMB_FLOWER_GUNDALF.get(), level);
            proj.setOwner(entity);
            proj.setBaseDamage(10.0);
            proj.setKnockback(1);
            proj.setSilent(true);
            proj.setPos(entity.getX(), entity.getY() + 2.0, entity.getZ());
            proj.shoot(look.x, look.y + 20.0, look.z, 1.0F, 40.0F);
            level.addFreshEntity(proj);
        }
        playSound(level, BlockPos.containing(entity.getX(), entity.getY() + 2.0, entity.getZ()), "minecraft:entity.ender_pearl.throw", 5.0F, (float) Mth.nextDouble(level.random, 0.9, 1.1));
    }

    private static boolean isAliveBoss(Entity entity) {
        return entity != null && entity.isAlive() && !entity.isRemoved()
                && (!(entity instanceof LivingEntity living) || living.getHealth() > 0.0F);
    }

    private static void playSound(ServerLevel level, BlockPos pos, String id, float vol, float pitch) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.HOSTILE, vol, pitch);
        }
    }
}
