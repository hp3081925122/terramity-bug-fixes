package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.ChthonicNectarCheckProcedure;
import net.mcreator.terramity.procedures.FairyBottleReviveProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 FairyBottleReviveProcedure 复活缺陷：
 * 1. 尊重 /kill、虚空伤害与已被其他饰品取消的死亡事件；
 * 2. 仅在服务端扣除仙灵瓶与返还空玻璃瓶，杜绝客户端预扣导致物品栏不同步；
 * 3. 按物品类型匹配仙灵瓶（兼容空 {} NBT），并完整保留原版“背包内超过 2 瓶时消耗多余至仅剩 1 瓶”的设计规则。
 */
@Mixin(value = FairyBottleReviveProcedure.class, remap = false)
public abstract class FairyBottleReviveFixMixin {
    private static final ResourceLocation FAIRY_USE = new ResourceLocation("terramity", "fairyuse");
    private static final ResourceLocation TOTEM_USE = new ResourceLocation("minecraft", "item.totem.use");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$safeFairyBottleRevive(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof Player player) || world == null || world.isClientSide()) {
            return;
        }
        if (event instanceof LivingDeathEvent lde) {
            if (lde.isCanceled() || lde.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
        }
        if (ChthonicNectarCheckProcedure.execute(player)) {
            return;
        }
        Item fairyItem = TerramityModItems.PINK_FAIRY_BOTTLE.get();
        if (!TmBugfixHelpers.inventoryHasItemType(player.getInventory(), new ItemStack(fairyItem))) {
            return;
        }
        if (event != null && event.isCancelable()) {
            event.setCanceled(true);
        } else if (event != null && event.hasResult()) {
            event.setResult(Event.Result.DENY);
        }
        TmWave3Helper.playSoundServer(world, x, y, z, FAIRY_USE, SoundSource.NEUTRAL, 1.0F, 1.0F);
        TmWave3Helper.playSoundServer(world, x, y, z, TOTEM_USE, SoundSource.NEUTRAL, 1.0F, 1.0F);
        player.getInventory().clearOrCountMatchingItems(p -> p.is(fairyItem), 1, player.inventoryMenu.getCraftSlots());
        ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(Items.GLASS_BOTTLE, 1));
        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 40, 0.0, 0.0, 0.0, 0.1);
        }
        player.setHealth(Math.min(12.0F, player.getMaxHealth()));

        // 保留原模组 Tooltip 明确声明的平衡机制：超过 2 瓶时消耗多余仙灵瓶仅保留 1 瓶
        int remaining = 0;
        IItemHandler handler = player.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
        if (handler != null) {
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack s = handler.getStackInSlot(i);
                if (!s.isEmpty() && s.is(fairyItem)) {
                    remaining += s.getCount();
                }
            }
        }
        if (remaining > 1) {
            int extra = remaining - 1;
            player.getInventory().clearOrCountMatchingItems(p -> p.is(fairyItem), extra, player.inventoryMenu.getCraftSlots());
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(Items.GLASS_BOTTLE, extra));
        }
    }
}
