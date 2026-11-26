package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.item.VelocityFlipItem;
import net.mcreator.terramity.procedures.VelocityFlipRightclickedProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 VelocityFlipRightclickedProcedure：
 * 1. 服务端速度反转后设置 hurtMarked = true 与 resetFallDistance() 同步客户端；
 * 2. 对各轴速度进行 [-4.0, 4.0] 钳制并校验实体仍存活，避免极端速度引发踢服或穿墙。
 */
@Mixin(value = VelocityFlipRightclickedProcedure.class, remap = false)
public abstract class VelocityFlipFixMixin {
    private static final ResourceLocation TOME_SOUND = new ResourceLocation("terramity", "tomeuse");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeVelocityFlip(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null) {
            return;
        }
        if (itemstack != null && itemstack.getItem() instanceof VelocityFlipItem) {
            itemstack.getOrCreateTag().putString("geckoAnim", "tome_use");
        }
        if (entity instanceof Player player) {
            player.getCooldowns().addCooldown(itemstack.getItem(), 100);
        }
        TmWave3Helper.playSoundServer(world, entity.getX(), entity.getY(), entity.getZ(), TOME_SOUND, SoundSource.NEUTRAL, 0.35F, 1.0F);
        if (!world.isClientSide()) {
            TerramityMod.queueServerWork(10, () -> {
                if (!entity.isAlive() || entity.isRemoved()) {
                    return;
                }
                Vec3 v = entity.getDeltaMovement();
                double vx = Mth.clamp(v.x * -2.5, -4.0, 4.0);
                double vy = Mth.clamp(v.y * -2.5, -4.0, 4.0);
                double vz = Mth.clamp(v.z * -2.5, -4.0, 4.0);
                entity.setDeltaMovement(vx, vy, vz);
                entity.hurtMarked = true;
                entity.resetFallDistance();
            });
        }
    }
}
