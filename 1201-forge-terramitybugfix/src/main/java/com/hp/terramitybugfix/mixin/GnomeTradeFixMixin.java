package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.GetRandomGnomeItemProcedure;
import net.mcreator.terramity.procedures.GnomeRightClickedOnEntityProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.items.ItemHandlerHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 GnomeRightClickedOnEntityProcedure 吞没整组 Boss 战利品缺陷：
 * 原代码先从背包扣 1 个后直接调用 setItemInHand 覆盖整格手持槽位，若玩家手持一组（>1）Boss 掉落物，剩余物品会被全部蒸发删除。
 * 改为直接对当前手持物品 stack.shrink(1) 并通过 ItemHandlerHelper 安全发奖。
 */
@Mixin(value = GnomeRightClickedOnEntityProcedure.class, remap = false)
public abstract class GnomeTradeFixMixin {
    private static final TagKey<Item> BOSS_DROP_TAG = ItemTags.create(new ResourceLocation("terramity", "boss_drop"));
    private static final ResourceLocation TRADE_SOUND = new ResourceLocation("minecraft", "entity.wandering_trader.yes");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeGnomeTrade(
            LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (entity == null || !(sourceentity instanceof Player player) || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (entity.getPersistentData().getBoolean("hat")) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (main.is(Items.EMERALD) || off.is(Items.EMERALD)) {
            ItemStack emeraldStack = main.is(Items.EMERALD) ? main : off;
            if (!player.getAbilities().instabuild) {
                emeraldStack.shrink(1);
            }
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(TerramityModItems.RED_GNOME_HAT_HELMET.get(), 1));
            entity.getPersistentData().putBoolean("hat", true);
            playTradeFx(serverLevel, x, y, z);
            return;
        }
        InteractionHand tradeHand = null;
        if (main.is(BOSS_DROP_TAG)) {
            tradeHand = InteractionHand.MAIN_HAND;
        } else if (off.is(BOSS_DROP_TAG)) {
            tradeHand = InteractionHand.OFF_HAND;
        }
        if (tradeHand != null) {
            ItemStack held = player.getItemInHand(tradeHand);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            ItemStack reward = GetRandomGnomeItemProcedure.execute().copy();
            reward.setCount(1);
            if (held.isEmpty()) {
                player.setItemInHand(tradeHand, reward);
            } else {
                ItemHandlerHelper.giveItemToPlayer(player, reward);
            }
            player.getInventory().setChanged();
            playTradeFx(serverLevel, x, y, z);
        }
    }

    private static void playTradeFx(ServerLevel level, double x, double y, double z) {
        TmWave3Helper.playSoundServer(level, x, y, z, TRADE_SOUND, SoundSource.NEUTRAL, 1.0F, 1.2F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.2, z, 8, 0.2, 0.2, 0.2, 1.0);
    }
}
