package com.hp.terramitybugfix.mixin;

import net.mcreator.terramity.init.TerramityModCompostableItems;
import net.mcreator.terramity.init.TerramityModItems;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 TerramityModCompostableItems 在 FMLCommonSetupEvent 并行阶段直接裸写
 * 非线程安全的 ComposterBlock.COMPOSTABLES 的启动竞态崩服隐患，改为 event.enqueueWork 安全入队。
 */
@Mixin(value = TerramityModCompostableItems.class, remap = false)
public abstract class TerramityCompostablesSafeMixin {
    @Inject(method = "addComposterItems", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$enqueueCompostables(FMLCommonSetupEvent event, CallbackInfo ci) {
        ci.cancel();
        if (event != null) {
            event.enqueueWork(() -> ComposterBlock.COMPOSTABLES.put(TerramityModItems.CARDBOARD.get(), 0.2F));
        }
    }
}
