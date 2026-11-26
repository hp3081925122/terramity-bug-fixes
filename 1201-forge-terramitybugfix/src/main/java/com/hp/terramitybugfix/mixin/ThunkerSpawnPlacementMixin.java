package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.entity.ThunkerEntity;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 Thunker 刷怪谓词：补齐和平模式检查、排除蘑菇岛/深暗之域，并遵循原版基础怪物生成光照/方块检查。
 */
@Mixin(value = ThunkerEntity.class, remap = false)
public abstract class ThunkerSpawnPlacementMixin {
    @Redirect(
            method = "init",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/SpawnPlacements;register(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/SpawnPlacements$Type;Lnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/world/entity/SpawnPlacements$SpawnPredicate;)V",
                    remap = true
            )
    )
    private static <T extends Mob> void terramitybugfix$wrapThunkerSpawnPredicate(
            EntityType<T> entityType,
            SpawnPlacements.Type placementType,
            Heightmap.Types heightmapType,
            SpawnPlacements.SpawnPredicate<T> original
    ) {
        SpawnPlacements.register(entityType, placementType, heightmapType, (type, level, spawnType, pos, random) -> {
            if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPeacefulAndDensitySpawning)) {
                if (level.getDifficulty() == Difficulty.PEACEFUL || TmBugfixHelpers.isExcludedSpawnBiome(level, pos)) {
                    return false;
                }
                if (!Monster.isDarkEnoughToSpawn(level, pos, random) || !Mob.checkMobSpawnRules(type, level, spawnType, pos, random)) {
                    return false;
                }
            }
            return original.test(type, level, spawnType, pos, random);
        });
    }
}
