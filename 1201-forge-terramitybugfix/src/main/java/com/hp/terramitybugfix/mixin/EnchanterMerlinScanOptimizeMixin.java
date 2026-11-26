package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmBlockScanOptimizer;
import net.mcreator.terramity.entity.EnchanterMerlinEntity;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.procedures.EnchanterMerlinOnEntityTickUpdateProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 消除双子巫师 Boss 梅林（EnchanterMerlin）死亡转阶段的单 tick 204 万次方块扫描（以及找不到祭坛时每 20 tick 重复狂扫 8 次的严重卡服漏洞）：
 * 提前用 LevelChunkSection 调色板过滤高速定位 OFFERING_PEDESTAL 并置位 DATA_pFound，完整保留粒子与退场动画。
 */
@Mixin(value = EnchanterMerlinOnEntityTickUpdateProcedure.class, remap = false)
public abstract class EnchanterMerlinScanOptimizeMixin {
    @Inject(method = "execute", at = @At("HEAD"))
    private static void terramitybugfix$prelocatePedestalFast(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (world == null || !(entity instanceof EnchanterMerlinEntity merlin)) {
            return;
        }
        if (!Boolean.TRUE.equals(merlin.getEntityData().get(EnchanterMerlinEntity.DATA_bothDeath))) {
            return;
        }
        if (Boolean.TRUE.equals(merlin.getEntityData().get(EnchanterMerlinEntity.DATA_pFound))) {
            return;
        }
        BlockPos found = TmBlockScanOptimizer.findNearestBlockFast(
                world, (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z),
                63, 63, TerramityModBlocks.OFFERING_PEDESTAL.get()
        );
        if (found != null) {
            merlin.getEntityData().set(EnchanterMerlinEntity.DATA_pX, found.getX());
            merlin.getEntityData().set(EnchanterMerlinEntity.DATA_pY, found.getY());
            merlin.getEntityData().set(EnchanterMerlinEntity.DATA_pZ, found.getZ());
        } else {
            merlin.getEntityData().set(EnchanterMerlinEntity.DATA_pX, (int) x);
            merlin.getEntityData().set(EnchanterMerlinEntity.DATA_pY, (int) y);
            merlin.getEntityData().set(EnchanterMerlinEntity.DATA_pZ, (int) z);
        }
        merlin.getEntityData().set(EnchanterMerlinEntity.DATA_pFound, true);
    }
}
