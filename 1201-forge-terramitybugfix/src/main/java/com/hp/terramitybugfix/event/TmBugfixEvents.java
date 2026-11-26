package com.hp.terramitybugfix.event;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import com.hp.terramitybugfix.util.TmWave2Helper;
import com.hp.terramitybugfix.util.TmWave3Helper;
import com.hp.terramitybugfix.util.TmWorkQueueBridge;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.world.inventory.AmmoBagUIMenu;
import net.mcreator.terramity.world.inventory.BloodContractUIMenu;
import net.mcreator.terramity.world.inventory.OcarinaOfPowerUIMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * 服务端生命周期、药水状态防漏洞/防 CME、相位伤害免疫与便携容器安全事件处理。
 */
public final class TmBugfixEvents {
    private TmBugfixEvents() {
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenWorkQueue)) {
            TmWorkQueueBridge.clearWorkQueue();
        }
        TmEffectFixHelper.clearDeferredEffectOps();
        TmWave2Helper.clearRuntimeState();
        TmWave3Helper.clearRuntimeState();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            TmEffectFixHelper.flushDeferredEffectOps();
            TmWave2Helper.tickDelayedDestructions(event.getServer());
            TmWave3Helper.tickWave3(event.getServer());
        }
    }

    /**
     * 拦截挖掘技能生成的临时方块（纸板堡垒、临时梯子、垂滴叶步），直接还原原状态且不产出掉落物，杜绝无限刷方块漏洞。
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos pos = event.getPos();
        if (TmWave2Helper.isTemporaryBlock(serverLevel, pos)) {
            BlockState restore = TmWave2Helper.consumeRestoreState(serverLevel, pos);
            serverLevel.setBlock(pos, restore, 3);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        TmEffectFixHelper.repairCorruptedPlayerState(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        TmEffectFixHelper.repairCorruptedPlayerState(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player == null || player.level().isClientSide()) {
            return;
        }
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            player.getPersistentData().putBoolean("down", false);
        }
        TmWave3Helper.clearFullAutoFor(player);
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            if (player.getPersistentData().contains(TmEffectFixHelper.UT_PREV_GAMEMODE_KEY)) {
                TmEffectFixHelper.endUniversalTranscendence(player);
            }
            if (player.getPersistentData().getBoolean(TmEffectFixHelper.DF_GRANTED_KEY)) {
                TmEffectFixHelper.revokeDivineFlightIfGranted(player, true);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity == null || entity.level().isClientSide()) {
            return;
        }
        if (entity instanceof Player player) {
            player.getPersistentData().putBoolean("down", false);
            TmWave3Helper.clearFullAutoFor(player);
            if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
                if (player.getPersistentData().contains(TmEffectFixHelper.UT_PREV_GAMEMODE_KEY)) {
                    TmEffectFixHelper.endUniversalTranscendence(player);
                }
            }
        }
    }

    /**
     * 免疫（IMMUNITY）效果在源头拦截 9 种负面效果施加，彻底取代每 tick 在 tickEffects 迭代中 removeEffect 引发的 CME。
     */
    @SubscribeEvent
    public static void onMobEffectApplicable(MobEffectEvent.Applicable event) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        LivingEntity entity = event.getEntity();
        MobEffectInstance incoming = event.getEffectInstance();
        if (entity == null || incoming == null || entity.level().isClientSide()) {
            return;
        }
        if (entity.hasEffect(TerramityModMobEffects.IMMUNITY.get())
                && TmEffectFixHelper.isImmunityBlockedEffect(incoming.getEffect())) {
            event.setResult(Event.Result.DENY);
        }
    }

    /**
     * 标记自然过期的药水效果，使神圣飞行惩罚与诅咒扣血仅在自然到期时触发，不被喝牛奶或刷新续期误爆。
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMobEffectExpiredPre(MobEffectEvent.Expired event) {
        MobEffectInstance inst = event.getEffectInstance();
        if (inst != null) {
            TmEffectFixHelper.setNaturalExpiringEffect(inst.getEffect());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMobEffectExpiredPost(MobEffectEvent.Expired event) {
        TmEffectFixHelper.clearNaturalExpiringEffect();
    }

    /**
     * 用标准伤害事件实现相位（PHASING）效果的无敌判定，代替直接覆写 Entity#setInvulnerable，同时保留 /kill 与虚空伤害。
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target == null || target.level().isClientSide()) {
            return;
        }
        if (target.hasEffect(TerramityModMobEffects.PHASING.get())
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    /**
     * 服务端监听丢弃便携容器物品（弹药袋、血契、力量陶笛），强制立即关闭服务端对应菜单，修复仅客户端关闭的联机脱手漏洞。
     */
    @SubscribeEvent
    public static void onItemTossed(ItemTossEvent event) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            return;
        }
        Player player = event.getPlayer();
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        Item tossed = event.getEntity().getItem().getItem();
        if ((tossed == TerramityModItems.AMMO_BAG.get() && serverPlayer.containerMenu instanceof AmmoBagUIMenu)
                || (tossed == TerramityModItems.BLOOD_CONTRACT.get() && serverPlayer.containerMenu instanceof BloodContractUIMenu)
                || (tossed == TerramityModItems.OCARINA_OF_POWER.get() && serverPlayer.containerMenu instanceof OcarinaOfPowerUIMenu)) {
            serverPlayer.closeContainer();
        }
    }
}
