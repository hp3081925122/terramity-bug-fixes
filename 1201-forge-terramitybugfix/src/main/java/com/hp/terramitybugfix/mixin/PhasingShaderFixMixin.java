package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.procedures.PhasingShaderProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 PhasingShaderProcedure：
 * 1. 彻底隔离客户端 Minecraft.getInstance() 引用，避免专用服务端隐患；
 * 2. 客户端仅对本地玩家生效，不再被多人模式下其他玩家的状态劫持画面；
 * 3. 无 Terramity 效果时仅关闭 Terramity 自身的 4 个后处理着色器，不再每 tick 误关旁观模式或其他模组的着色器。
 */
@Mixin(value = PhasingShaderProcedure.class, remap = false)
public abstract class PhasingShaderFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$safeHandleShader(Event event, LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (world == null || entity == null || !world.isClientSide()) {
            ci.cancel();
            return;
        }
        if (!TmBugfixConfig.getClient(TmBugfixConfig.CLIENT.fixPhasingShaderConflict)) {
            return;
        }
        ci.cancel();
        TmBugfixHelpers.handlePhasingShaderSafe(entity);
    }
}
