package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.SuperSnifferSpawnProcProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复雷击转化超级嗅探兽（SuperSnifferSpawnProcProcedure）：
 * 1. 增加幂等标记并检测实体存活/移除状态，杜绝同一只嗅探兽被多 tick 雷击刷出多只 Boss；
 * 2. 取消雷击伤害事件本身，避免约半数情况下嗅探兽先被雷劈死而转化失败。
 */
@Mixin(value = SuperSnifferSpawnProcProcedure.class, remap = false)
public abstract class SuperSnifferSpawnIdempotentMixin {
    @Unique
    private static final String TERRAMITYBUGFIX$TRANSFORMED_TAG = "terramitybugfix_super_sniffer_transformed";

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$guardLightningTransform(
            Event event,
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixSuperSnifferLightningSpawn)) {
            return;
        }
        if (!(entity instanceof Sniffer sniffer)) {
            return;
        }
        if (event != null && event.isCancelable()) {
            event.setCanceled(true);
        }
        if (world != null && !world.isClientSide()) {
            if (sniffer.isRemoved() || !sniffer.isAlive() || sniffer.getPersistentData().getBoolean(TERRAMITYBUGFIX$TRANSFORMED_TAG)) {
                ci.cancel();
                return;
            }
            sniffer.getPersistentData().putBoolean(TERRAMITYBUGFIX$TRANSFORMED_TAG, true);
        }
    }
}
