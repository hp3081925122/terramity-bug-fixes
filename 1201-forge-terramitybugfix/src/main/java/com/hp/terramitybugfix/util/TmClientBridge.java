package com.hp.terramitybugfix.util;

import java.util.Set;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.ScouterOverlayDisplayOverlayIngameProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 仅在客户端物理环境按需加载的隔离桥接类，防止专用服务端加载 net.minecraft.client 类崩服。
 */
@OnlyIn(Dist.CLIENT)
public final class TmClientBridge {
    private static final ResourceLocation SHADER_INVERT = new ResourceLocation("minecraft", "shaders/post/invert.json");
    private static final ResourceLocation SHADER_FLIP = new ResourceLocation("minecraft", "shaders/post/flip.json");
    private static final ResourceLocation SHADER_WOBBLE = new ResourceLocation("minecraft", "shaders/post/wobble.json");
    private static final ResourceLocation SHADER_SCAN = new ResourceLocation("minecraft", "shaders/post/scan_pincushion.json");
    private static final Set<String> TERRAMITY_SHADERS = Set.of(
            "minecraft:shaders/post/invert.json",
            "minecraft:shaders/post/flip.json",
            "minecraft:shaders/post/wobble.json",
            "minecraft:shaders/post/scan_pincushion.json"
    );

    private TmClientBridge() {
    }

    public static void displayItemActivation(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.gameRenderer != null && stack != null && !stack.isEmpty()) {
            mc.gameRenderer.displayItemActivation(stack);
        }
    }

    /**
     * 安全处理 Terramity 后处理着色器：
     * 1. 仅对本地玩家生效，杜绝多人模式被附近其他玩家的状态劫持画面；
     * 2. 退出效果时仅关闭 Terramity 自身加载的 4 个着色器，不破坏旁观视角或其他模组的后处理着色器。
     */
    public static void handlePhasingShaderClient(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gameRenderer == null || mc.player == null || entity != mc.player) {
            return;
        }
        ResourceLocation desired = null;
        if (entity instanceof LivingEntity living) {
            if (living.hasEffect(TerramityModMobEffects.PHASING.get())) {
                desired = SHADER_INVERT;
            } else if (living.hasEffect(TerramityModMobEffects.FLIPPED_GRAVITY.get())) {
                desired = SHADER_FLIP;
            } else if (living.hasEffect(TerramityModMobEffects.DIZZY.get())) {
                desired = SHADER_WOBBLE;
            } else if (ScouterOverlayDisplayOverlayIngameProcedure.execute(entity)) {
                desired = SHADER_SCAN;
            }
        }
        PostChain current = mc.gameRenderer.currentEffect();
        if (desired != null) {
            if (current == null) {
                mc.gameRenderer.loadEffect(desired);
            }
        } else if (current != null && TERRAMITY_SHADERS.contains(current.getName())) {
            mc.gameRenderer.shutdownEffect();
        }
    }
}
