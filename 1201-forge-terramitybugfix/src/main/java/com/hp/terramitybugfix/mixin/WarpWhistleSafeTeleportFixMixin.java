package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.WarpWhistlePlayerFinishesUsingItemProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 WarpWhistlePlayerFinishesUsingItemProcedure 多处致命缺陷：
 * 1. 起跳与落地同步 hurtMarked = true 并重置 fallDistance；
 * 2. 放置跃迁龙卷（WARP_TORNADO）前仅允许替换空气或可替换方块，严禁覆盖容器、方块实体与不可破坏方块；
 * 3. 下界/末地传送落点执行安全地面探测，避免把玩家直接丢入下界岩浆海、嵌墙窒息或末地虚空；
 * 4. 延时回调校验玩家仍存活且处于同维度。
 */
@Mixin(value = WarpWhistlePlayerFinishesUsingItemProcedure.class, remap = false)
public abstract class WarpWhistleSafeTeleportFixMixin {
    private static final ResourceLocation POOF_SOUND = new ResourceLocation("terramity", "poof");
    private static final ResourceLocation CHORUS_SOUND = new ResourceLocation("minecraft", "item.chorus_fruit.teleport");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeWarpWhistle(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null) {
            return;
        }
        BlockPos originPos = BlockPos.containing(x, y, z);
        if (!world.canSeeSkyFromBelowWater(originPos)) {
            return;
        }
        if (entity instanceof LivingEntity lv) {
            lv.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            lv.removeEffect(TerramityModMobEffects.WARPING.get());
        }
        if (entity instanceof Player player && itemstack != null) {
            player.getCooldowns().addCooldown(itemstack.getItem(), 2400);
        }
        TmWave3Helper.playSoundServer(world, x, y, z, POOF_SOUND, SoundSource.PLAYERS, 3.0F, 1.0F);
        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, x, y + 0.3, z, 20, 3.0, 3.0, 3.0, 0.2);
        }
        entity.setDeltaMovement(new Vec3(0.0, 5.0, 0.0));
        entity.hurtMarked = true;
        entity.resetFallDistance();

        if (!(world instanceof ServerLevel serverLevel)) {
            return;
        }
        final ResourceKey<Level> originDim = serverLevel.dimension();
        final BlockPos safeTarget = resolveSafeSpawnPos(serverLevel, entity);

        TerramityMod.queueServerWork(10, () -> {
            if (!serverLevel.isLoaded(originPos)) {
                return;
            }
            BlockState existing = serverLevel.getBlockState(originPos);
            if (!existing.hasBlockEntity() && (existing.isAir() || existing.canBeReplaced())) {
                serverLevel.setBlock(originPos, TerramityModBlocks.WARP_TORNADO.get().defaultBlockState(), 3);
                BlockEntity be = serverLevel.getBlockEntity(originPos);
                if (be != null) {
                    be.getPersistentData().putDouble("xSpawnPos", safeTarget.getX());
                    be.getPersistentData().putDouble("ySpawnPos", safeTarget.getY());
                    be.getPersistentData().putDouble("zSpawnPos", safeTarget.getZ());
                    BlockState bs = serverLevel.getBlockState(originPos);
                    serverLevel.sendBlockUpdated(originPos, bs, bs, 3);
                }
            }
        });

        TerramityMod.queueServerWork(30, () -> {
            if (!entity.isAlive() || entity.isRemoved() || !entity.level().dimension().equals(originDim)) {
                return;
            }
            if (entity instanceof LivingEntity lv) {
                lv.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 25, 0, false, false));
            }
            entity.setDeltaMovement(Vec3.ZERO);
            entity.hurtMarked = true;
            entity.resetFallDistance();
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, x, y + 1.0, z, 45, 0.0, 0.0, 0.0, 0.2);
            TmWave3Helper.playSoundServer(serverLevel, x, y, z, CHORUS_SOUND, SoundSource.PLAYERS, 1.0F, 1.0F);

            double dx = safeTarget.getX() + 0.5;
            double dy = safeTarget.getY();
            double dz = safeTarget.getZ() + 0.5;
            entity.teleportTo(dx, dy, dz);
            if (entity instanceof ServerPlayer sp) {
                sp.connection.teleport(dx, dy, dz, entity.getYRot(), entity.getXRot());
            }
            TmWave3Helper.playSoundServer(serverLevel, dx, dy, dz, CHORUS_SOUND, SoundSource.PLAYERS, 1.0F, 1.0F);
        });
    }

    private static BlockPos resolveSafeSpawnPos(ServerLevel level, Entity entity) {
        int rawX = level.getLevelData().getXSpawn();
        int rawY = level.getLevelData().getYSpawn();
        int rawZ = level.getLevelData().getZSpawn();
        if (entity instanceof ServerPlayer sp && sp.getRespawnDimension().equals(level.dimension()) && sp.getRespawnPosition() != null) {
            BlockPos resp = sp.getRespawnPosition();
            rawX = resp.getX();
            rawY = resp.getY();
            rawZ = resp.getZ();
        }
        if (level.dimension() == Level.NETHER) {
            rawX /= 8;
            rawZ /= 8;
            return findSafeColumnPos(level, rawX, Math.max(32, Math.min(118, rawY)), rawZ, 32, 122);
        }
        if (level.dimension() == Level.END) {
            BlockPos found = findSafeColumnPos(level, rawX, Math.max(level.getMinBuildHeight() + 4, rawY), rawZ, level.getMinBuildHeight() + 2, 128);
            if (found != null) {
                return found;
            }
            // 末地无立足点时回退至主岛安全平台坐标
            return findSafeColumnPos(level, 0, 64, 0, 48, 128) != null
                    ? findSafeColumnPos(level, 0, 64, 0, 48, 128)
                    : new BlockPos(0, 66, 0);
        }
        // 主世界或自定义维度：确认脚下安全，否则提升至地表高度
        BlockPos candidate = new BlockPos(rawX, rawY, rawZ);
        if (isSafeStandPos(level, candidate)) {
            return candidate;
        }
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rawX, rawZ);
        return new BlockPos(rawX, Math.max(level.getMinBuildHeight() + 2, surfaceY), rawZ);
    }

    private static BlockPos findSafeColumnPos(ServerLevel level, int x, int preferY, int z, int minY, int maxY) {
        for (int offset = 0; offset <= (maxY - minY); offset++) {
            int up = preferY + offset;
            if (up <= maxY && isSafeStandPos(level, new BlockPos(x, up, z))) {
                return new BlockPos(x, up, z);
            }
            int down = preferY - offset;
            if (down >= minY && isSafeStandPos(level, new BlockPos(x, down, z))) {
                return new BlockPos(x, down, z);
            }
        }
        return new BlockPos(x, Math.max(minY, Math.min(maxY, preferY)), z);
    }

    private static boolean isSafeStandPos(ServerLevel level, BlockPos feet) {
        BlockState below = level.getBlockState(feet.below());
        BlockState atFeet = level.getBlockState(feet);
        BlockState atHead = level.getBlockState(feet.above());
        return below.blocksMotion()
                && below.getFluidState().isEmpty()
                && !atFeet.blocksMotion() && atFeet.getFluidState().isEmpty()
                && !atHead.blocksMotion() && atHead.getFluidState().isEmpty();
    }
}
