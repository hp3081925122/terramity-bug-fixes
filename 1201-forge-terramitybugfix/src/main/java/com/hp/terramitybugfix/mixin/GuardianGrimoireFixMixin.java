package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModEntities;
import net.mcreator.terramity.item.GuardianGrimoireItem;
import net.mcreator.terramity.procedures.GuardianGrimoireRightclickedProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复并优化 GuardianGrimoireRightclickedProcedure：
 * 10 tick 回调前校验施法者存活，并将 6 次重复方块光线裁剪合并为单次裁剪。
 */
@Mixin(value = GuardianGrimoireRightclickedProcedure.class, remap = false)
public abstract class GuardianGrimoireFixMixin {
    private static final ResourceLocation TOME_SOUND = new ResourceLocation("terramity", "tomeuse");
    private static final ResourceLocation LASER_SOUND = new ResourceLocation("terramity", "tg_hand_laser");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeGuardianGrimoire(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || itemstack == null) {
            return;
        }
        if (itemstack.getItem() instanceof GuardianGrimoireItem) {
            itemstack.getOrCreateTag().putString("geckoAnim", "tome_use");
        }
        if (entity instanceof Player player) {
            player.getCooldowns().addCooldown(itemstack.getItem(), 200);
        }
        TmWave3Helper.playSoundServer(world, entity.getX(), entity.getY(), entity.getZ(), TOME_SOUND, SoundSource.NEUTRAL, 0.35F, 1.0F);

        if (!world.isClientSide()) {
            TerramityMod.queueServerWork(10, () -> {
                if (!entity.isAlive() || entity.isRemoved() || !(entity.level() instanceof ServerLevel serverLevel)) {
                    return;
                }
                Vec3 eye = entity.getEyePosition(1.0F);
                Vec3 look = entity.getViewVector(1.0F);
                BlockPos hitPos = serverLevel.clip(new ClipContext(eye, eye.add(look.scale(3.5)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, entity)).getBlockPos();
                Entity spawned = TerramityModEntities.TG_HAND.get().spawn(serverLevel, hitPos, MobSpawnType.MOB_SUMMONED);
                if (spawned != null) {
                    spawned.setDeltaMovement(0.0, 0.0, 0.0);
                }
                TmWave3Helper.playSoundServer(serverLevel, hitPos.getX(), hitPos.getY(), hitPos.getZ(), LASER_SOUND, SoundSource.NEUTRAL, 2.0F, 1.0F);
            });
        }
    }
}
