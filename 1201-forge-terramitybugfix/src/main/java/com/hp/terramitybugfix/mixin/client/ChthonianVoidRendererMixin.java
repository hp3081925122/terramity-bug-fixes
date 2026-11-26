package com.hp.terramitybugfix.mixin.client;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmClientCache;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.mcreator.terramity.ChthonianVoidBlockEntityRenderer;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 根治 Chthonian Void 渲染器每帧重编译 GLSL 着色器导致的 2 FPS 暴跌与显存泄漏，
 * 并增加相邻同类方块隐藏面剔除，大幅降低冥渊地牢顶点提交量。
 */
@Mixin(value = ChthonianVoidBlockEntityRenderer.class, remap = false)
public abstract class ChthonianVoidRendererMixin<T extends BlockEntity> {
    @Unique
    private static RenderType terramitybugfix$cachedRenderType;

    @Unique
    private static RenderType terramitybugfix$getCachedRenderType() {
        RenderType rt = terramitybugfix$cachedRenderType;
        if (rt == null) {
            rt = RenderType.create(
                    "terramitybugfix_chthonian_void",
                    DefaultVertexFormat.POSITION,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(new RenderStateShard.ShaderStateShard(TmClientCache::getChthonianVoidShader))
                            .setTextureState(RenderStateShard.MultiTextureStateShard.builder()
                                    .add(ChthonianVoidBlockEntityRenderer.TEXTURE_1, false, false)
                                    .add(ChthonianVoidBlockEntityRenderer.TEXTURE_1, false, false)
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

    @Inject(method = "renderFace", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$cullAdjacentVoidFace(
            T blockEntity,
            Matrix4f pose,
            VertexConsumer consumer,
            float x0,
            float x1,
            float y0,
            float y1,
            float z0,
            float z1,
            float z2,
            float z3,
            Direction direction,
            CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getClient(TmBugfixConfig.CLIENT.cullAdjacentChthonianVoidFaces)) {
            return;
        }
        if (blockEntity == null || direction == null) {
            return;
        }
        Level level = blockEntity.getLevel();
        if (level != null && level.getBlockState(blockEntity.getBlockPos().relative(direction)).is(TerramityModBlocks.CHTHONIAN_VOID.get())) {
            ci.cancel();
        }
    }
}
