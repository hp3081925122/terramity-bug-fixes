package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.DoubleJumpOnKeyPressedProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 修复 DoubleJumpOnKeyPressedProcedure 多人联机失效与双饰品同时消耗问题：
 * 1. 服务端修改实体速度后必须标记 hurtMarked = true 并重置 fallDistance，否则联机客户端直接丢弃垂直速度包；
 * 2. 用 !entity.onGround() 替代仅探测脚下 +0.6 单点空气的判定；
 * 3. 瓶中云与瓶中飓风改为互斥 else if，每次按键仅消耗一次空中跳跃。
 */
@Mixin(value = DoubleJumpOnKeyPressedProcedure.class, remap = false)
public abstract class DoubleJumpFixMixin {
    private static final ResourceLocation POOF_SOUND = new ResourceLocation("terramity", "poof");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$syncAndSeparateDoubleJump(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity lv) || world == null || lv.onGround() || lv.isInWater()) {
            return;
        }
        if (CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.CLOUD_IN_A_BOTTLE.get(), lv).isPresent()
                && lv.getPersistentData().getBoolean("canDoubleJump")) {
            performAirJump(world, x, y, z, lv, 0.6);
            lv.getPersistentData().putBoolean("canDoubleJump", false);
        } else if (CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.HURRICANE_IN_A_JAR.get(), lv).isPresent()) {
            double charges = lv.getPersistentData().getDouble("hurricaneJump");
            if (charges > 0.0) {
                double vy = charges == 3.0 ? 0.9 : (charges == 2.0 ? 0.7 : (charges == 1.0 ? 0.6 : 0.5));
                performAirJump(world, x, y, z, lv, vy);
                lv.getPersistentData().putDouble("hurricaneJump", charges - 1.0);
            }
        }
    }

    private static void performAirJump(LevelAccessor world, double x, double y, double z, LivingEntity lv, double vy) {
        TmWave3Helper.playSoundServer(world, x, y, z, POOF_SOUND, SoundSource.NEUTRAL, 1.0F, 1.0F);
        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CLOUD, x, y, z, 20, 1.0, 0.0, 1.0, 0.05);
        }
        Vec3 motion = lv.getDeltaMovement();
        lv.setDeltaMovement(motion.x, vy, motion.z);
        lv.hurtMarked = true;
        lv.resetFallDistance();
    }
}
