package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import com.hp.terramitybugfix.util.TmWave2Helper;
import java.util.ArrayList;
import java.util.List;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.entity.AntimatterSupernovaEntity;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.EntityInvulnerableProcedure;
import net.mcreator.terramity.procedures.SupernovaExplosionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复反物质超新星爆炸（SupernovaExplosionProcedure）：
 * 1. 将半径 39（约 25 万格）单 tick 同步破坏改为分帧限额队列（每 tick 2048 格），彻底消除看门狗崩服并保护箱子/不可破坏方块；
 * 2. 尊重 ALLOW_TERRAMITY_EXPLOSIVES 与 mobGriefing 游戏规则；
 * 3. 修复 200 tick 后误移除 entity 而非 entityiterator 的 TREMOR 效果，并合并为单个延迟任务，消除每实体独立入队风暴；
 * 4. 击飞生物时补充 hurtMarked=true 同步给客户端。
 */
@Mixin(value = SupernovaExplosionProcedure.class, remap = false)
public abstract class SupernovaExplosionFixMixin {
    private static final ResourceKey<DamageType> ENERGY_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("terramity", "energy"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeSupernova(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        EntityInvulnerableProcedure.execute(entity);
        BlockPos centerPos = BlockPos.containing(x, y, z);
        playSound(serverLevel, centerPos, "terramity:antimatter_supernova_hum");
        playSound(serverLevel, centerPos, "terramity:antimatter_supernova_ambient");
        playSound(serverLevel, centerPos, "terramity:antimatter_supernova_explosion");

        Vec3 center = new Vec3(x, y, z);
        DamageSource energySource = new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ENERGY_DAMAGE));
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(35.0))) {
            if (target instanceof AntimatterSupernovaEntity || !target.isAlive()) {
                continue;
            }
            target.setDeltaMovement(new Vec3(
                    (target.getX() - entity.getX()) / 16.0,
                    (target.getY() - entity.getY()) / 16.0,
                    (target.getZ() - entity.getZ()) / 16.0
            ));
            target.hurtMarked = true;
            target.hurt(energySource, 100.0F);
        }

        List<LivingEntity> shocked = new ArrayList<>();
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(100.0))) {
            if (!target.isAlive() || target instanceof AntimatterSupernovaEntity) {
                continue;
            }
            target.addEffect(new MobEffectInstance(TerramityModMobEffects.TREMOR.get(), 280, 0, false, false));
            shocked.add(target);
        }
        if (!shocked.isEmpty()) {
            TerramityMod.queueServerWork(200, () -> {
                for (LivingEntity target : shocked) {
                    if (target.isAlive() && !target.isRemoved() && target.level() == serverLevel) {
                        target.removeEffect(TerramityModMobEffects.TREMOR.get());
                        target.addEffect(new MobEffectInstance(TerramityModMobEffects.TREMBLING.get(), 100, 0, false, false));
                    }
                }
            });
        }

        serverLevel.sendParticles(TerramityModParticleTypes.ANTIMATTER.get(), x, y, z, 60, 0.0, 0.0, 0.0, 0.33);
        serverLevel.sendParticles(TerramityModParticleTypes.ANTIMATTER.get(), x, y, z, 60, 0.0, 0.0, 0.0, 0.5);

        if (TmBugfixHelpers.canTerramityExplosiveBreakBlocks(serverLevel)) {
            TmWave2Helper.enqueueSphereDestruction(serverLevel, x, y, z, 39, 39);
        }
    }

    private static void playSound(ServerLevel level, BlockPos pos, String id) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.HOSTILE, 20.0F, 1.0F);
        }
    }
}
