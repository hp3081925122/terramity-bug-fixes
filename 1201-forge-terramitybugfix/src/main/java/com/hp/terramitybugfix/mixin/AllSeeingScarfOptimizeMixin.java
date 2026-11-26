package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.procedures.AllSeeingScarfProcProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化 AllSeeingScarfProcProcedure：消除 200x200x200 全实体双次扫描与无意义排序，直接单次查询 LivingEntity 列表。
 */
@Mixin(value = AllSeeingScarfProcProcedure.class, remap = false)
public abstract class AllSeeingScarfOptimizeMixin {
    private static final ResourceLocation HEXED_SOUND = new ResourceLocation("terramity", "hexed");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$singlePassGlowScan(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel)) {
            return;
        }
        serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 35, 0.0, 0.5, 0.0, 0.2);
        TmWave3Helper.playSoundServer(serverLevel, x, y, z, HEXED_SOUND, SoundSource.PLAYERS, 3.0F, 1.0F);
        Vec3 center = new Vec3(x, y, z);
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(100.0))) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
        }
    }
}
