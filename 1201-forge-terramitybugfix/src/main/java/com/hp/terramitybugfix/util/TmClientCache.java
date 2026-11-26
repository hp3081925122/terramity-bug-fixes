package com.hp.terramitybugfix.util;

import com.hp.terramitybugfix.TerramityBugfixMod;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.resource.PathPackResources;

/**
 * 客户端渲染缓存与高优先级覆盖资源包中心：
 * 1. 通过 RegisterShadersEvent 统一缓存 Chthonian Void 与 Moonstone Lamp 的自定义着色器，
 *    根治原模组每帧 new ShaderInstance() 重新编译 GLSL 导致的 2 FPS 暴跌与显存泄漏；
 * 2. 维护模型重载代数，供 14 套盔甲模型缓存安全响应 F3+T 资源重载；
 * 3. 通过 AddPackFindersEvent 注册始终启用且位于顶层（TOP）的内置客户端覆盖资源包，
 *    解决 Forge 1.20.1 mod_resources 合并顺序导致 assets/terramity/ 覆写被原模组反覆盖的问题。
 */
@OnlyIn(Dist.CLIENT)
public final class TmClientCache {
    private static final ResourceLocation CHTHONIAN_SHADER_ID = new ResourceLocation("terramity", "rendertype_chthonian_void");
    private static final ResourceLocation MOONSTONE_SHADER_ID = new ResourceLocation("terramity", "rendertype_moonstone_lamp");
    private static final AtomicInteger MODEL_RELOAD_GEN = new AtomicInteger(1);

    @Nullable
    private static volatile ShaderInstance chthonianVoidShader;
    @Nullable
    private static volatile ShaderInstance moonstoneLampShader;

    private TmClientCache() {
    }

    public static void registerClientBus(IEventBus modEventBus) {
        modEventBus.addListener(TmClientCache::onRegisterShaders);
        modEventBus.addListener(TmClientCache::onAddLayers);
        modEventBus.addListener(TmClientCache::onAddPackFinders);
    }

    private static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        var modFile = ModList.get().getModFileById(TerramityBugfixMod.MODID);
        if (modFile == null) {
            return;
        }
        Path resourcePath = modFile.getFile().findResource("resourcepacks/terramity_client_overrides");
        if (!Files.exists(resourcePath)) {
            TerramityBugfixMod.LOGGER.warn("[TerramityBugFix] Built-in client override pack path not found: {}", resourcePath);
            return;
        }
        event.addRepositorySource(consumer -> {
            Pack pack = Pack.readMetaAndCreate(
                    "terramitybugfix_client_overrides",
                    Component.literal("Terramity Bug Fixes Overrides"),
                    true,
                    id -> new PathPackResources(id, true, resourcePath),
                    PackType.CLIENT_RESOURCES,
                    Pack.Position.TOP,
                    PackSource.BUILT_IN
            );
            if (pack != null) {
                consumer.accept(pack);
            }
        });
    }

    private static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), CHTHONIAN_SHADER_ID, DefaultVertexFormat.POSITION),
                    shader -> chthonianVoidShader = shader
            );
        } catch (IOException e) {
            TerramityBugfixMod.LOGGER.error("[TerramityBugFix] Failed to register cached chthonian void shader", e);
        }
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), MOONSTONE_SHADER_ID, DefaultVertexFormat.POSITION),
                    shader -> moonstoneLampShader = shader
            );
        } catch (IOException e) {
            TerramityBugfixMod.LOGGER.error("[TerramityBugFix] Failed to register cached moonstone lamp shader", e);
        }
    }

    private static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        MODEL_RELOAD_GEN.incrementAndGet();
    }

    public static int getModelReloadGen() {
        return MODEL_RELOAD_GEN.get();
    }

    @Nullable
    public static ShaderInstance getChthonianVoidShader() {
        ShaderInstance cached = chthonianVoidShader;
        if (cached != null) {
            return cached;
        }
        // 兜底：若资源重载前被首次访问，仅初始化一次并缓存
        synchronized (TmClientCache.class) {
            if (chthonianVoidShader == null) {
                try {
                    chthonianVoidShader = new ShaderInstance(
                            Minecraft.getInstance().getResourceManager(),
                            CHTHONIAN_SHADER_ID,
                            DefaultVertexFormat.POSITION
                    );
                } catch (IOException e) {
                    TerramityBugfixMod.LOGGER.error("[TerramityBugFix] Fallback chthonian void shader load failed", e);
                }
            }
            return chthonianVoidShader;
        }
    }

    @Nullable
    public static ShaderInstance getMoonstoneLampShader() {
        ShaderInstance cached = moonstoneLampShader;
        if (cached != null) {
            return cached;
        }
        synchronized (TmClientCache.class) {
            if (moonstoneLampShader == null) {
                try {
                    moonstoneLampShader = new ShaderInstance(
                            Minecraft.getInstance().getResourceManager(),
                            MOONSTONE_SHADER_ID,
                            DefaultVertexFormat.POSITION
                    );
                } catch (IOException e) {
                    TerramityBugfixMod.LOGGER.error("[TerramityBugFix] Fallback moonstone lamp shader load failed", e);
                }
            }
            return moonstoneLampShader;
        }
    }
}
