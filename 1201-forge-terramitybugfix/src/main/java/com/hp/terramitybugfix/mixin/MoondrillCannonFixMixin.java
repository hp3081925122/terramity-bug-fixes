package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import com.hp.terramitybugfix.util.TmWave2Helper;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.HashSet;
import java.util.Set;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.block.MoondrillCannonBlock;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.LargeMuzzleSmokeCloudProcedure;
import net.mcreator.terramity.procedures.MoonExplosionProcedure;
import net.mcreator.terramity.procedures.MoondrillCannonRedstoneOnProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复月钻加农炮发射逻辑（MoondrillCannonRedstoneOnProcedure）：
 * 1. 严格保护基岩、末地传送门框架、命令方块、凋灵/龙免疫方块与容器，修复原版无硬度校验直接穿透销毁基岩的严重漏洞；
 * 2. 尊重 ALLOW_TERRAMITY_EXPLOSIVES 与 mobGriefing，且对垂直 250 格光柱内重叠方块坐标去重，避免重复调用 8000+ 次 setBlock；
 * 3. 对命中生物按实体 ID 去重并仅伤害 LivingEntity，防止掉落物被抹除或同一目标被连续命中 250 次。
 */
@Mixin(value = MoondrillCannonRedstoneOnProcedure.class, remap = false)
public abstract class MoondrillCannonFixMixin {
    private static final ResourceKey<DamageType> SHOCK_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("terramity", "electric_shock"));
    private static final ResourceLocation SOUND_CANNON = new ResourceLocation("terramity", "moondrill_cannon");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeMoondrillFire(LevelAccessor world, double x, double y, double z, BlockState blockstate, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (world.isClientSide() || !(world instanceof ServerLevel serverLevel) || blockstate == null) {
            return;
        }
        if (!blockstate.hasProperty(MoondrillCannonBlock.BLOCKSTATE)) {
            return;
        }

        int stateVal = blockstate.getValue(MoondrillCannonBlock.BLOCKSTATE);
        BlockPos pos = BlockPos.containing(x, y, z);

        if (stateVal == 0) {
            BlockPos below = pos.below();
            if (serverLevel.getBlockState(below).is(TerramityModBlocks.BATTERY.get())) {
                serverLevel.setBlock(below, Blocks.AIR.defaultBlockState(), 3);
                serverLevel.levelEvent(2001, below, Block.getId(TerramityModBlocks.BATTERY.get().defaultBlockState()));
                BlockState cur = serverLevel.getBlockState(pos);
                if (cur.hasProperty(MoondrillCannonBlock.BLOCKSTATE)) {
                    serverLevel.setBlock(pos, cur.setValue(MoondrillCannonBlock.BLOCKSTATE, 1), 3);
                }
            }
            return;
        }

        if (stateVal != 1) {
            return;
        }

        BlockState cur = serverLevel.getBlockState(pos);
        if (cur.hasProperty(MoondrillCannonBlock.BLOCKSTATE)) {
            serverLevel.setBlock(pos, cur.setValue(MoondrillCannonBlock.BLOCKSTATE, 2), 3);
            serverLevel.scheduleTick(pos, cur.getBlock(), 1);
        }

        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_CANNON);
        if (sound != null) {
            serverLevel.playSound(null, pos, sound, SoundSource.BLOCKS, 12.0F, 1.0F);
        }

        double xPos = x + 0.5;
        double zPos = z + 0.5;
        LargeMuzzleSmokeCloudProcedure.execute(serverLevel, xPos, y + 1.0, zPos);
        serverLevel.sendParticles(TerramityModParticleTypes.ELECTRIC_SHOCK_PARTICLE.get(), xPos, y + 1.0, zPos, 35, 0.0, 0.0, 0.0, 0.225);

        int topY = Math.min(serverLevel.getMaxBuildHeight() - 1, pos.getY() + 252);
        DamageSource shockSource = new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SHOCK_DAMAGE));
        Set<Integer> hitIds = new HashSet<>();

        // 一次垂直柱形 AABB 查询命中所有光柱内活体生物并去重，替代 250 次小盒扫描
        AABB beamBox = new AABB(xPos - 0.75, y + 1.5, zPos - 0.75, xPos + 0.75, topY + 1.0, zPos + 0.75);
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, beamBox, LivingEntity::isAlive)) {
            if (hitIds.add(target.getId())) {
                target.hurt(shockSource, 50.0F);
                target.addEffect(new MobEffectInstance(TerramityModMobEffects.ELECTRIC_SHOCK_EFFECT.get(), 60, 0));
            }
        }

        // 每 2 格补一次光束粒子（显著减少 500 个粒子网络包，视觉连贯）
        for (int dy = 2; dy <= 250; dy += 2) {
            double py = y + dy;
            if (py > topY) {
                break;
            }
            serverLevel.sendParticles(ParticleTypes.SMOKE, xPos, py, zPos, Mth.nextInt(serverLevel.random, 3, 5), 0.0, 0.0, 0.0, 0.01);
            serverLevel.sendParticles(TerramityModParticleTypes.ELECTRIC_SHOCK_PARTICLE.get(), xPos, py, zPos, Mth.nextInt(serverLevel.random, 3, 5), 0.0, 0.0, 0.0, 0.01);
        }

        // 破坏地形时按坐标去重，严格保护不可破坏方块与容器
        if (TmBugfixHelpers.canTerramityExplosiveBreakBlocks(serverLevel)) {
            LongOpenHashSet visited = new LongOpenHashSet(4096);
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            int baseX = pos.getX();
            int baseZ = pos.getZ();
            int startY = pos.getY() + 2;
            for (int cy = startY; cy <= topY; cy++) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (dx * dx + dz * dz > 4) {
                            continue;
                        }
                        cursor.set(baseX + dx, cy, baseZ + dz);
                        if (!visited.add(cursor.asLong()) || !serverLevel.isLoaded(cursor)) {
                            continue;
                        }
                        BlockState st = serverLevel.getBlockState(cursor);
                        if (!TmWave2Helper.isProtectedFromMassDestruction(serverLevel, cursor, st)) {
                            serverLevel.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        TerramityMod.queueServerWork(70, () -> {
            long timeOfDay = serverLevel.getDayTime() % 24000L;
            if (timeOfDay > 17500L && timeOfDay < 18500L && serverLevel.dimension() == Level.OVERWORLD) {
                MoonExplosionProcedure.execute(serverLevel, x, y, z);
            }
        });
    }
}
