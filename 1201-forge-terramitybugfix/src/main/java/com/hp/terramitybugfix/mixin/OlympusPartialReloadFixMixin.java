package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.item.OlympusItem;
import net.mcreator.terramity.procedures.NoAmmoInInventoryProcedure;
import net.mcreator.terramity.procedures.OlympusReloadMathProcedure;
import net.mcreator.terramity.procedures.OlympusRightclickedProcedure;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 OlympusRightclickedProcedure 局部装弹分支缺陷：
 * 原代码对 reload6/reload5 错用 ammoLoaded == 1.0 / == 2.0 精确比较，导致空膛且背包有 5 或 6 发弹药时错误跌落到 reload4 仅装填 4 发。
 * 改为精确计算需装填弹数 toLoad = min(7 - loaded, available)，完整支持 1~7 发全部装填动画与延时队列。
 */
@Mixin(value = OlympusRightclickedProcedure.class, remap = false)
public abstract class OlympusPartialReloadFixMixin {
    private static final int[] SHELL_DELAYS = {11, 21, 31, 42, 52, 63, 74};
    private static final int[] RELOAD_COOLDOWNS = {0, 20, 31, 42, 53, 64, 75, 86};
    private static final ResourceLocation PUMP_FIRST = new ResourceLocation("terramity", "pump_first");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$fixOlympusReloadBranch(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        if (entity == null || itemstack == null || !entity.isShiftKeyDown()) {
            return;
        }
        ItemStack offhand = entity instanceof LivingEntity lv ? lv.getOffhandItem() : ItemStack.EMPTY;
        if (offhand.getItem() != Blocks.AIR.asItem()) {
            return;
        }
        ci.cancel();
        itemstack.getOrCreateTag().putDouble("maxAmmo", 7.0);
        int loaded = Math.max(0, Math.min(7, (int) Math.round(itemstack.getOrCreateTag().getDouble("ammoLoaded"))));
        if (loaded >= 7) {
            if (entity instanceof Player player && !player.level().isClientSide()) {
                Component msg = TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixLocalization)
                        ? Component.translatable("message.terramitybugfix.already_loaded")
                        : Component.literal("Already loaded!");
                player.displayClientMessage(msg, true);
            }
            return;
        }
        Item shellItem = TerramityModItems.HELLSPEC_SHOTSHELLS.get();
        if (!(entity instanceof Player player) || !TmBugfixHelpers.inventoryHasItemType(player.getInventory(), new ItemStack(shellItem))) {
            NoAmmoInInventoryProcedure.execute(world, x, y, z, entity, itemstack);
            return;
        }
        int available = 0;
        IItemHandler handler = player.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
        if (handler != null) {
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack s = handler.getStackInSlot(i);
                if (!s.isEmpty() && s.is(shellItem)) {
                    available += s.getCount();
                }
            }
        }
        int toLoad = Math.min(7 - loaded, available);
        if (toLoad <= 0) {
            NoAmmoInInventoryProcedure.execute(world, x, y, z, entity, itemstack);
            return;
        }
        if (itemstack.getItem() instanceof OlympusItem) {
            itemstack.getOrCreateTag().putString("geckoAnim", "reload" + toLoad);
        }
        player.getCooldowns().addCooldown(itemstack.getItem(), RELOAD_COOLDOWNS[toLoad]);
        if (!world.isClientSide()) {
            for (int i = 0; i < toLoad; i++) {
                TerramityMod.queueServerWork(SHELL_DELAYS[i], () -> OlympusReloadMathProcedure.execute(world, entity, itemstack));
            }
            TerramityMod.queueServerWork(1, () -> TmWave3Helper.playSoundServer(world, x, y, z, PUMP_FIRST, SoundSource.PLAYERS, 2.0F, 1.0F));
        }
    }
}
