package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.procedures.WarpTornadoEntityWalksOnTheBlockProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复跃迁龙卷（WarpTornadoEntityWalksOnTheBlockProcedure）三项高危问题：
 * 1. 提前在踩踏瞬间捕获目标坐标，修复 30 tick 延迟期间龙卷风消散后读取 BE 失败被传送至 (-1, -1, -1) 窒息的 Bug；
 * 2. 增加 40 tick 防重入冷却，防止站立期间每 tick 重复入队几十个传送任务；
 * 3. 起飞与落点同步设置 hurtMarked 与重置摔落距离，且 30 tick 后校验实体仍存活且未切维度。
 */
@Mixin(value = WarpTornadoEntityWalksOnTheBlockProcedure.class, remap = false)
public abstract class WarpTornadoWalkFixMixin {
    private static final String TAG_COOLDOWN = "tm_warp_tornado_cd";
    private static final ResourceLocation POOF_SOUND = new ResourceLocation("terramity", "poof");
    private static final ResourceLocation TP_SOUND = new ResourceLocation("minecraft", "item.chorus_fruit.teleport");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeTornadoWarp(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        long now = serverLevel.getGameTime();
        if (now < entity.getPersistentData().getLong(TAG_COOLDOWN)) {
            return;
        }

        BlockPos pos = BlockPos.containing(x, y, z);
        BlockEntity be = serverLevel.getBlockEntity(pos);
        if (be == null) {
            return;
        }
        CompoundTag data = be.getPersistentData();
        if (!data.contains("xSpawnPos") || !data.contains("ySpawnPos") || !data.contains("zSpawnPos")) {
            return;
        }
        double targetX = data.getDouble("xSpawnPos");
        double targetY = data.getDouble("ySpawnPos");
        double targetZ = data.getDouble("zSpawnPos");

        entity.getPersistentData().putLong(TAG_COOLDOWN, now + 40L);
        playSound(serverLevel, pos, POOF_SOUND, 3.0F);
        serverLevel.sendParticles(ParticleTypes.CLOUD, x, y + 0.3, z, 20, 3.0, 3.0, 3.0, 0.2);
        entity.setDeltaMovement(new Vec3(0.0, 5.0, 0.0));
        entity.hurtMarked = true;

        final double finalX = entity.level().dimension() == Level.NETHER ? targetX / 8.0 : targetX;
        final double finalY = targetY;
        final double finalZ = entity.level().dimension() == Level.NETHER ? targetZ / 8.0 : targetZ;

        TerramityMod.queueServerWork(30, () -> {
            if (!entity.isAlive() || entity.isRemoved() || entity.level() != serverLevel) {
                return;
            }
            if (entity instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 25, 0, false, false));
            }
            entity.setDeltaMovement(Vec3.ZERO);
            entity.resetFallDistance();
            entity.hurtMarked = true;
            serverLevel.sendParticles(ParticleTypes.CLOUD, x, y + 1.0, z, 45, 0.0, 0.0, 0.0, 0.2);
            playSound(serverLevel, pos, TP_SOUND, 1.0F);

            entity.teleportTo(finalX, finalY, finalZ);
            if (entity instanceof ServerPlayer sp) {
                sp.connection.teleport(finalX, finalY, finalZ, sp.getYRot(), sp.getXRot());
            }
            playSound(serverLevel, BlockPos.containing(finalX, finalY, finalZ), TP_SOUND, 1.0F);
        });
    }

    private static void playSound(ServerLevel level, BlockPos pos, ResourceLocation id, float volume) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(id);
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.PLAYERS, volume, 1.0F);
        }
    }
}
