package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmMapColorTable;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 为 Terramity 中 159 个缺失 .mapColor(...) 定义（默认回退为 MapColor.NONE 透明穿透）的方块补齐精准贴图采样地图色，
 * 修复原版地图与 Xaero 小地图/世界地图中这些方块完全隐形的问题。
 */
@Mixin(BlockBehaviour.class)
public abstract class BlockMapColorMixin {
    @Inject(method = "defaultMapColor", at = @At("RETURN"), cancellable = true)
    private void terramitybugfix$fillMissingMapColor(CallbackInfoReturnable<MapColor> cir) {
        if (cir.getReturnValue() == MapColor.NONE) {
            MapColor mapped = TmMapColorTable.lookup(this.getClass().getName());
            if (mapped != null) {
                cir.setReturnValue(mapped);
            }
        }
    }
}
