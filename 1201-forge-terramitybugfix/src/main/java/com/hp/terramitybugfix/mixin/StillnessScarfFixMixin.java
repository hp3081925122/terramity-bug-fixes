package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.StillnessScarfProcProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 修复 StillnessScarfProcProcedure 静止判定失效问题：
 * 服务端 ServerPlayer 的 getDeltaMovement().x/z 恒为 0，原代码导致奔跑移动时也常驻 1.5 倍增伤。
 * 改为基于实体实际水平帧位移（|x - xo| 与 |z - zo| < 0.005）判定是否真正静止。
 */
@Mixin(value = StillnessScarfProcProcedure.class, remap = false)
public abstract class StillnessScarfFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;D)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$realStationaryCheck(Event event, Entity sourceentity, double amount, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(sourceentity instanceof LivingEntity lv) || !(event instanceof LivingHurtEvent hurt)) {
            return;
        }
        if (hurt.isCanceled() || hurt.getAmount() <= 0.0F) {
            return;
        }
        if (CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.STILLNESS_SCARF.get(), lv).isPresent()) {
            double dx = Math.abs(lv.getX() - lv.xo);
            double dz = Math.abs(lv.getZ() - lv.zo);
            if (dx < 0.005 && dz < 0.005) {
                hurt.setAmount((float) (hurt.getAmount() * 1.5));
            }
        }
    }
}
