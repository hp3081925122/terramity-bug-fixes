package com.hp.terramitybugfix.util;

import com.hp.terramitybugfix.TerramityBugfixMod;
import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.ForgeMod;

/**
 * 药水与状态效果安全辅助中心：
 * 1. 管理反转重力与攻击定身的瞬态属性修饰符，避免覆写持久化 BaseValue；
 * 2. 提供延迟移除/添加状态效果队列，彻底消除 LivingEntity#tickEffects 中的 CME；
 * 3. 统一管理超凡入圣（UniversalTranscendence）与神圣飞行（DivineFlight）的安全状态保存与恢复；
 * 4. 追踪自然过期状态（区分自然到期与牛奶/刷新）。
 */
public final class TmEffectFixHelper {
    public static final UUID FLIPPED_GRAVITY_UUID = UUID.fromString("9e7d3c2b-8f1a-4b6e-a3c1-2d5e7f901a4b");
    public static final UUID ENTITY_ATTACKING_UUID = UUID.fromString("4a2c8e1f-6b9d-4c3a-9e5f-1b7d3a8c5e20");
    public static final UUID MORTAL_FLIGHT_UUID = UUID.fromString("18e430b3-5643-42bb-98f8-ec10e72fbefc");

    public static final String UT_PREV_GAMEMODE_KEY = "terramitybugfix_ut_prev_gamemode";
    public static final String UT_PREV_NOGRAV_KEY = "terramitybugfix_ut_prev_nograv";
    public static final String DF_GRANTED_KEY = "terramitybugfix_df_granted";

    private static final ThreadLocal<MobEffect> NATURAL_EXPIRING_EFFECT = new ThreadLocal<>();
    private static final ThreadLocal<Integer> EFFECT_RENEWAL_DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final Queue<Runnable> DEFERRED_EFFECT_OPS = new ArrayDeque<>();

    private TmEffectFixHelper() {
    }

    /**
     * 进入 LivingEntity#onEffectUpdated 续期属性重挂窗口，避免活跃药水刷新时误触发 removeAttributeModifiers 到期逻辑。
     */
    public static void enterEffectRenewal() {
        EFFECT_RENEWAL_DEPTH.set(EFFECT_RENEWAL_DEPTH.get() + 1);
    }

    /**
     * 退出 LivingEntity#onEffectUpdated 续期属性重挂窗口。
     */
    public static void exitEffectRenewal() {
        int next = EFFECT_RENEWAL_DEPTH.get() - 1;
        if (next <= 0) {
            EFFECT_RENEWAL_DEPTH.remove();
        } else {
            EFFECT_RENEWAL_DEPTH.set(next);
        }
    }

    /**
     * 判断当前线程是否正处于药水活跃续期属性重挂阶段。
     */
    public static boolean isInEffectRenewal() {
        return EFFECT_RENEWAL_DEPTH.get() > 0;
    }

    public static void setNaturalExpiringEffect(MobEffect effect) {
        NATURAL_EXPIRING_EFFECT.set(effect);
    }

    public static void clearNaturalExpiringEffect() {
        NATURAL_EXPIRING_EFFECT.remove();
    }

    public static boolean isNaturallyExpiring(MobEffect effect) {
        return effect != null && NATURAL_EXPIRING_EFFECT.get() == effect;
    }

    /**
     * 延迟至当前服务端 Tick 末尾移除药水，避免在 LivingEntity#tickEffects 迭代过程中触发 CME。
     */
    public static void deferRemoveEffect(LivingEntity entity, MobEffect effect) {
        if (entity == null || effect == null) {
            return;
        }
        if (entity.level().isClientSide()) {
            return;
        }
        if (!entity.hasEffect(effect)) {
            return;
        }
        synchronized (DEFERRED_EFFECT_OPS) {
            DEFERRED_EFFECT_OPS.add(() -> {
                if (entity.isAlive() && !entity.isRemoved() && entity.hasEffect(effect)) {
                    entity.removeEffect(effect);
                }
            });
        }
    }

    /**
     * 延迟至当前服务端 Tick 末尾添加药水，避免在 LivingEntity#tickEffects 迭代过程中触发 CME。
     */
    public static void deferAddEffect(LivingEntity entity, MobEffectInstance instance) {
        if (entity == null || instance == null || entity.level().isClientSide()) {
            return;
        }
        synchronized (DEFERRED_EFFECT_OPS) {
            DEFERRED_EFFECT_OPS.add(() -> {
                if (entity.isAlive() && !entity.isRemoved()) {
                    entity.addEffect(instance);
                }
            });
        }
    }

    public static void flushDeferredEffectOps() {
        int guard = 0;
        while (guard < 4096) {
            Runnable op;
            synchronized (DEFERRED_EFFECT_OPS) {
                op = DEFERRED_EFFECT_OPS.poll();
            }
            if (op == null) {
                break;
            }
            guard++;
            try {
                op.run();
            } catch (Throwable t) {
                TerramityBugfixMod.LOGGER.error("[TerramityBugFix] Error running deferred effect operation", t);
            }
        }
    }

    public static void clearDeferredEffectOps() {
        synchronized (DEFERRED_EFFECT_OPS) {
            DEFERRED_EFFECT_OPS.clear();
        }
    }

    public static void applyTransientModifierSafe(LivingEntity entity, Attribute attribute, UUID uuid, String name, double amount, AttributeModifier.Operation op) {
        if (entity == null || attribute == null) {
            return;
        }
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (instance.getModifier(uuid) == null) {
            instance.addTransientModifier(new AttributeModifier(uuid, name, amount, op));
        }
    }

    public static void removeModifierSafe(LivingEntity entity, Attribute attribute, UUID uuid) {
        if (entity == null || attribute == null) {
            return;
        }
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null && instance.getModifier(uuid) != null) {
            instance.removeModifier(uuid);
        }
    }

    public static boolean isImmunityBlockedEffect(MobEffect effect) {
        if (effect == null) {
            return false;
        }
        return effect == MobEffects.HUNGER
                || effect == MobEffects.WEAKNESS
                || effect == MobEffects.WITHER
                || effect == MobEffects.POISON
                || effect == MobEffects.MOVEMENT_SLOWDOWN
                || effect == MobEffects.DARKNESS
                || effect == MobEffects.BLINDNESS
                || effect == TerramityModMobEffects.NYXIUM_FIRE.get()
                || effect == TerramityModMobEffects.DIZZY.get();
    }

    /**
     * 安全开始超凡入圣：仅在首次进入时保存精确原始 GameType，绝不将冒险/旁观模式升级为创造模式。
     */
    public static void startUniversalTranscendence(Entity entity) {
        if (entity == null || entity.level().isClientSide()) {
            return;
        }
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(UT_PREV_NOGRAV_KEY)) {
            data.putBoolean(UT_PREV_NOGRAV_KEY, entity.isNoGravity());
        }
        entity.setNoGravity(true);

        if (entity instanceof ServerPlayer serverPlayer) {
            if (!data.contains(UT_PREV_GAMEMODE_KEY)) {
                GameType current = serverPlayer.gameMode.getGameModeForPlayer();
                data.putInt(UT_PREV_GAMEMODE_KEY, current.getId());
                data.putBoolean("isCreative", current == GameType.CREATIVE);
            }
            if (serverPlayer.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
                serverPlayer.setGameMode(GameType.SPECTATOR);
            }
        }
    }

    /**
     * 安全结束或回滚超凡入圣：精确恢复进入前记录的原游戏模式与无重力状态。
     */
    public static void endUniversalTranscendence(Entity entity) {
        if (entity == null || entity.level().isClientSide()) {
            return;
        }
        CompoundTag data = entity.getPersistentData();
        if (data.contains(UT_PREV_NOGRAV_KEY)) {
            entity.setNoGravity(data.getBoolean(UT_PREV_NOGRAV_KEY));
            data.remove(UT_PREV_NOGRAV_KEY);
        } else {
            entity.setNoGravity(false);
        }

        if (entity instanceof ServerPlayer serverPlayer) {
            if (data.contains(UT_PREV_GAMEMODE_KEY)) {
                int savedId = data.getInt(UT_PREV_GAMEMODE_KEY);
                data.remove(UT_PREV_GAMEMODE_KEY);
                data.remove("isCreative");
                GameType target = GameType.byId(savedId);
                if (serverPlayer.gameMode.getGameModeForPlayer() != target) {
                    serverPlayer.setGameMode(target);
                }
            }
        }
    }

    /**
     * 清理神圣飞行授予的权限，绝不误删创造/旁观模式或其他模组授予的飞行权。
     */
    public static void revokeDivineFlightIfGranted(Player player, boolean clearFlyingToo) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        if (player.isCreative() || player.isSpectator()) {
            data.remove(DF_GRANTED_KEY);
            return;
        }
        if (!data.getBoolean(DF_GRANTED_KEY)) {
            return;
        }
        boolean changed = false;
        if (player.getAbilities().mayfly) {
            player.getAbilities().mayfly = false;
            changed = true;
        }
        if (clearFlyingToo && player.getAbilities().flying) {
            player.getAbilities().flying = false;
            changed = true;
        }
        if (clearFlyingToo) {
            data.remove(DF_GRANTED_KEY);
        }
        if (changed) {
            player.onUpdateAbilities();
        }
    }

    /**
     * 登录与重生时的属性与残留状态自愈。
     */
    public static void repairCorruptedPlayerState(Player player) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.repairCorruptedPlayerAttributesOnLogin)) {
            AttributeInstance stepAttr = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
            if (stepAttr != null && stepAttr.getBaseValue() < 0.0) {
                TerramityBugfixMod.LOGGER.info(
                        "[TerramityBugFix] Repaired corrupted negative STEP_HEIGHT_ADDITION base value ({} -> 0.0) for player {}",
                        stepAttr.getBaseValue(), player.getGameProfile().getName());
                stepAttr.setBaseValue(0.0);
            }
            AttributeInstance gravityAttr = player.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
            if (gravityAttr != null) {
                double base = gravityAttr.getBaseValue();
                if (base < 0.0 || Math.abs(base - 0.02) < 1.0e-4) {
                    TerramityBugfixMod.LOGGER.info(
                            "[TerramityBugFix] Repaired corrupted ENTITY_GRAVITY base value ({} -> 0.08) for player {}",
                            base, player.getGameProfile().getName());
                    gravityAttr.setBaseValue(0.08);
                }
            }
            AttributeInstance speedAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if (speedAttr != null) {
                double base = speedAttr.getBaseValue();
                if (base < 0.0 || base > 5.0) {
                    TerramityBugfixMod.LOGGER.info(
                            "[TerramityBugFix] Repaired corrupted MOVEMENT_SPEED base value ({} -> 0.1) for player {}",
                            base, player.getGameProfile().getName());
                    speedAttr.setBaseValue(0.1);
                }
            }
        }
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            if (!player.hasEffect(TerramityModMobEffects.UNIVERSAL_TRANSCENDENCE.get())
                    && player.getPersistentData().contains(UT_PREV_GAMEMODE_KEY)) {
                endUniversalTranscendence(player);
            }
            if (!player.hasEffect(TerramityModMobEffects.DIVINE_FLIGHT.get())
                    && player.getPersistentData().getBoolean(DF_GRANTED_KEY)) {
                revokeDivineFlightIfGranted(player, true);
            }
        }
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            player.getPersistentData().putBoolean("down", false);
        }
    }
}
