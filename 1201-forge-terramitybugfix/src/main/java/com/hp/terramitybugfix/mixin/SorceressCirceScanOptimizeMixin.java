package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmBlockScanOptimizer;
import net.mcreator.terramity.entity.SorceressCirceEntity;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.procedures.SorceressCirceOnEntityTickUpdateProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 消除双子巫师 Boss 瑟曦（SorceressCirce）死亡转阶段召唤甘道夫时的单 tick 204 万次方块暴力扫描卡死问题：
 * 在进入原方法第 112 行 127x127x127 扫描前，预先使用 LevelChunkSection 调色板过滤高速定位 OFFERING_PEDESTAL
 * 并置位 DATA_pFound，从而彻底跳过原本 2,048,383 次 getBlockState 的死循环，完整保留原有 AI、粒子与召唤逻辑。
 */
@Mixin(value = SorceressCirceOnEntityTickUpdateProcedure.class, remap = false)
public abstract class SorceressCirceScanOptimizeMixin {
    @Inject(method = "execute", at = @At("HEAD"))
    private static void terramitybugfix$prelocatePedestalFast(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (world == null || !(entity instanceof SorceressCirceEntity circe)) {
            return;
        }
        if (!Boolean.TRUE.equals(circe.getEntityData().get(SorceressCirceEntity.DATA_bothDead))) {
            return;
        }
        if (Boolean.TRUE.equals(circe.getEntityData().get(SorceressCirceEntity.DATA_pFound))) {
            return;
        }
        // 原逻辑会在 deathTimer 递增后判断 (deathTimer % 20 == 0)，提前定位可使所有后续 tick 直接跳过百万级扫描
        BlockPos found = TmBlockScanOptimizer.findNearestBlockFast(
                world, (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z),
                63, 63, TerramityModBlocks.OFFERING_PEDESTAL.get()
        );
        if (found != null) {
            circe.getEntityData().set(SorceressCirceEntity.DATA_pX, found.getX());
            circe.getEntityData().set(SorceressCirceEntity.DATA_pY, found.getY());
            circe.getEntityData().set(SorceressCirceEntity.DATA_pZ, found.getZ());
        } else {
            circe.getEntityData().set(SorceressCirceEntity.DATA_pX, (int) x);
            circe.getEntityData().set(SorceressCirceEntity.DATA_pY, (int) y);
            circe.getEntityData().set(SorceressCirceEntity.DATA_pZ, (int) z);
        }
        circe.getEntityData().set(SorceressCirceEntity.DATA_pFound, true);
    }
}
