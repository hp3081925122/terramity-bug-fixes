package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.TimeObtainProcedure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 TimeObtainProcedure 无限刷取时之乐谱漏洞：
 * 1. 原代码对 getStackInSlot().copy() 执行减 1，从未真正消耗棱镜宝石；
 * 2. 原代码未校验玩家是否真的睡过一整夜，中途下床也会反复触发。
 */
@Mixin(value = TimeObtainProcedure.class, remap = false)
public abstract class TimeObtainFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$fixTimeSheetConsume(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) {
            return;
        }
        // 仅允许真正睡过夜晚（非中途主动离开或被打断醒来）触发
        if (event instanceof PlayerWakeUpEvent wakeEvent) {
            if (wakeEvent.wakeImmediately() || wakeEvent.updateLevel()) {
                return;
            }
        }
        Item jewelItem = TerramityModItems.PRISMATIC_JEWEL.get();
        Inventory inv = player.getInventory();
        boolean consumed = false;
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack stack = inv.items.get(i);
            if (!stack.isEmpty() && stack.is(jewelItem)) {
                stack.shrink(1);
                consumed = true;
                break;
            }
        }
        if (!consumed) {
            for (int i = 0; i < inv.offhand.size(); i++) {
                ItemStack stack = inv.offhand.get(i);
                if (!stack.isEmpty() && stack.is(jewelItem)) {
                    stack.shrink(1);
                    consumed = true;
                    break;
                }
            }
        }
        if (consumed) {
            inv.setChanged();
            ItemEntity drop = new ItemEntity(serverLevel, x, y, z, new ItemStack(TerramityModItems.MUSIC_SHEET_OF_TIME.get()));
            drop.setPickUpDelay(10);
            serverLevel.addFreshEntity(drop);
        }
    }
}
