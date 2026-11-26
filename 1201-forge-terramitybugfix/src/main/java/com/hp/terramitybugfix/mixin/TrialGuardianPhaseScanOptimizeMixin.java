package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmBlockScanOptimizer;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.entity.TrialGuardianEntity;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.TGPhaseTransitionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化试炼守卫（Trial Guardian）转阶段程序：用 LevelChunkSection 调色板过滤替换半径 49 球体的 97 万次暴力方块扫描，
 * 消除 Boss 转阶段瞬间的服务端主线程卡顿，同时 100% 保留原有音效、震颤效果与换皮逻辑。
 */
@Mixin(value = TGPhaseTransitionProcedure.class, remap = false)
public abstract class TrialGuardianPhaseScanOptimizeMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$optimizedPhaseTransition(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        ci.cancel();
        if (entity == null || world == null) {
            return;
        }
        if (entity instanceof LivingEntity living && !living.level().isClientSide()) {
            living.addEffect(new MobEffectInstance(TerramityModMobEffects.ENTITY_ATTACKING.get(), 85, 0, false, false));
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        TerramityMod.queueServerWork(14, () -> {
            if (!world.isClientSide() && world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("terramity", "trial_guardian_knuckles"));
                if (sound != null) {
                    level.playSound(null, pos, sound, SoundSource.NEUTRAL, 2.0F, 1.0F);
                }
            }
        });
        TerramityMod.queueServerWork(34, () -> {
            if (!world.isClientSide() && world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("terramity", "trial_guardian_knuckles"));
                if (sound != null) {
                    level.playSound(null, pos, sound, SoundSource.NEUTRAL, 2.0F, 0.95F);
                }
            }
        });
        TerramityMod.queueServerWork(52, () -> {
            if (!world.isClientSide() && world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("terramity", "trial_guardian_scream"));
                if (sound != null) {
                    level.playSound(null, pos, sound, SoundSource.NEUTRAL, 2.0F, 1.0F);
                }
            }
            Vec3 center = new Vec3(x, y, z);
            for (LivingEntity nearby : world.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(20.0))) {
                if (nearby != entity && !nearby.level().isClientSide()) {
                    nearby.addEffect(new MobEffectInstance(TerramityModMobEffects.TREMOR.get(), 50, 0));
                }
            }
        });
        TerramityMod.queueServerWork(54, () -> {
            if (!world.isClientSide() && world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("minecraft", "block.glass.break"));
                if (sound != null) {
                    level.playSound(null, pos, sound, SoundSource.NEUTRAL, 2.0F, 1.0F);
                }
            }
            TmBlockScanOptimizer.replaceBlockInSphereFast(
                    world, x, y, z, 49, TerramityModBlocks.SOUL_LAMP.get(), TerramityModBlocks.OMEN_LAMP.get()
            );
            if (entity instanceof TrialGuardianEntity guardian && !guardian.isRemoved()) {
                guardian.setTexture("trial_guardian_2");
            }
        });
    }
}
