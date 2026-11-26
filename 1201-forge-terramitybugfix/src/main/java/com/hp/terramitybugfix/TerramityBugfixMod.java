package com.hp.terramitybugfix;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.event.TmBugfixEvents;
import com.hp.terramitybugfix.util.TmClientCache;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Terramity Bug Fixes 主入口：负责注册双端配置、服务端事件与客户端着色器/缓存监听。
 */
@Mod(TerramityBugfixMod.MODID)
public final class TerramityBugfixMod {
    public static final String MODID = "terramitybugfix";
    public static final Logger LOGGER = LogUtils.getLogger();

    @SuppressWarnings("removal")
    public TerramityBugfixMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, TmBugfixConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, TmBugfixConfig.CLIENT_SPEC);
        MinecraftForge.EVENT_BUS.register(TmBugfixEvents.class);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TmClientCache.registerClientBus(modEventBus));
    }
}
