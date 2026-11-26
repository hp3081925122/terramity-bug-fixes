package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.entity.BlueFairyEntity;
import net.mcreator.terramity.entity.GreenFairyEntity;
import net.mcreator.terramity.entity.PinkFairyEntity;
import net.mcreator.terramity.procedures.FairySpawningConditionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 限制仙灵自然生成：排除蘑菇岛/深暗之域，并按配置控制局部半径内仙灵共存上限。
 */
@Mixin(value = FairySpawningConditionProcedure.class, remap = false)
public abstract class FairySpawningControlMixin {
    @Inject(method = "execute", at = @At("RETURN"), cancellable = true)
    private static void terramitybugfix$capFairySpawning(LevelAccessor world, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue()) || world == null) {
            return;
        }
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPeacefulAndDensitySpawning)) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (TmBugfixHelpers.isExcludedSpawnBiome(world, pos)) {
            cir.setReturnValue(false);
            return;
        }
        int cap = TmBugfixConfig.getCommonInt(TmBugfixConfig.COMMON.fairySpawnDensityCap);
        if (cap > 0) {
            int radius = TmBugfixConfig.getCommonInt(TmBugfixConfig.COMMON.spawnDensityCheckRadius);
            int count = world.getEntitiesOfClass(
                    Mob.class,
                    new AABB(pos).inflate(radius),
                    e -> e.isAlive() && (e instanceof BlueFairyEntity || e instanceof GreenFairyEntity || e instanceof PinkFairyEntity)
            ).size();
            if (count >= cap) {
                cir.setReturnValue(false);
            }
        }
    }
}
