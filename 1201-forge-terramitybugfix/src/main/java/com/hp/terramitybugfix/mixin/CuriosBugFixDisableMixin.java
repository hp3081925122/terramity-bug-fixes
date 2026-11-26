package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.CuriosBugFixProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 禁用原模组登录时强制扣除基础属性的 CuriosBugFixProcedure：
 * 当 40 件饰品已迁移为 Curios 原生 AttributeModifier 后，再运行此过程会导致玩家每次登录被永久扣血和重置跨步高度。
 */
@Mixin(value = CuriosBugFixProcedure.class, remap = false)
public abstract class CuriosBugFixDisableMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$disableBrokenLoginSubtractor(Event event, LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCuriosAttributes)) {
            ci.cancel();
        }
    }
}
