package com.hp.terramitybugfix.mixin.client;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmClientCache;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.mcreator.terramity.MoonstoneLampBlockEntityRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 根治 Moonstone Lamp 渲染器每帧重编译 GLSL 着色器导致的帧率暴跌与显存泄漏。
 */
@Mixin(value = MoonstoneLampBlockEntityRenderer.class, remap = false)
public abstract class MoonstoneLampRendererMixin {
    @Unique
    private static RenderType terramitybugfix$cachedRenderType;

    @Unique
    private static RenderType terramitybugfix$getCachedRenderType() {
        RenderType rt = terramitybugfix$cachedRenderType;
        if (rt == null) {
            rt = RenderType.create(
                    "terramitybugfix_moonstone_lamp",
                    DefaultVertexFormat.POSITION,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(new RenderStateShard.ShaderStateShard(TmClientCache::getMoonstoneLampShader))
                            .setTextureState(RenderStateShard.MultiTextureStateShard.builder()
                                    .add(MoonstoneLampBlockEntityRenderer.TEXTURE_1, false, false)
                                    .add(MoonstoneLampBlockEntityRenderer.TEXTURE_1, false, false)
                                    .build())
                            .createCompositeState(false)
            );
            terramitybugfix$cachedRenderType = rt;
        }
        return rt;
    }

    @Inject(method = "renderType", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$useCachedShaderRenderType(CallbackInfoReturnable<RenderType> cir) {
        if (TmBugfixConfig.getClient(TmBugfixConfig.CLIENT.cacheCustomBlockShaders)) {
            cir.setReturnValue(terramitybugfix$getCachedRenderType());
        }
    }
}
