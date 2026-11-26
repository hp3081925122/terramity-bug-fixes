package com.hp.terramitybugfix.util;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import net.mcreator.terramity.procedures.SlotNum1MathProcedure;
import net.mcreator.terramity.procedures.SlotNum2MathProcedure;
import net.mcreator.terramity.procedures.SlotNum3MathProcedure;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.Criterion;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 第三批（Wave 3）运行时辅助：
 * 1. 全自动枪械单会话防叠射速令牌；
 * 2. 命运眷顾（FortunesFavor）单条目滚轮状态机，替代单次装弹塞入 193 个延时任务；
 * 3. 多人 Boss 脱战判定（检查 Boss 周围是否存在其他存活的非创造/非旁观玩家）；
 * 4. 仅向施法者本人发送停音包，替代全局 /stopsound @a。
 */
public final class TmWave3Helper {
    private static final AtomicLong FULL_AUTO_SEQ = new AtomicLong(1L);
    private static final Map<UUID, FullAutoSession> ACTIVE_FULL_AUTO = new ConcurrentHashMap<>();
    private static final ThreadLocal<FullAutoCallCtx> CURRENT_FULL_AUTO_CTX = new ThreadLocal<>();
    private static final ThreadLocal<Integer> CONST_DIM_BASE_TICK_DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final Map<Integer, int[]> CACHED_SLOT_ARRAYS = new ConcurrentHashMap<>();
    private static final AdvancementProgress DUMMY_DONE_PROGRESS = createDummyDoneProgress();
    private static final List<FortuneRollState> ACTIVE_FORTUNE_ROLLS = new CopyOnWriteArrayList<>();

    private TmWave3Helper() {
    }

    private static AdvancementProgress createDummyDoneProgress() {
        AdvancementProgress progress = new AdvancementProgress();
        progress.update(Map.of("terramitybugfix_noop", new Criterion()), new String[][]{{"terramitybugfix_noop"}});
        progress.grantProgress("terramitybugfix_noop");
        return progress;
    }

    /**
     * 当整合包移除某条原模组进度导致 Advancement 为 null 时，返回已完成的占位 AdvancementProgress 防止 NPE 崩服。
     */
    public static AdvancementProgress getDummyDoneProgress() {
        return DUMMY_DONE_PROGRESS;
    }

    /**
     * 按容器槽位数复用连续索引数组，消除 BlockEntity#getSlotsForFace 每次调用的 IntStream.range().toArray() 堆分配。
     */
    public static int[] getCachedSlots(int size) {
        if (size <= 0) {
            return new int[0];
        }
        return CACHED_SLOT_ARRAYS.computeIfAbsent(size, len -> {
            int[] arr = new int[len];
            for (int i = 0; i < len; i++) {
                arr[i] = i;
            }
            return arr;
        });
    }

    public static void enterConstantDimBaseTick() {
        CONST_DIM_BASE_TICK_DEPTH.set(CONST_DIM_BASE_TICK_DEPTH.get() + 1);
    }

    public static void exitConstantDimBaseTick() {
        int next = CONST_DIM_BASE_TICK_DEPTH.get() - 1;
        if (next <= 0) {
            CONST_DIM_BASE_TICK_DEPTH.remove();
        } else {
            CONST_DIM_BASE_TICK_DEPTH.set(next);
        }
    }

    public static boolean isInConstantDimBaseTick() {
        return CONST_DIM_BASE_TICK_DEPTH.get() > 0;
    }

    /**
     * 为飞行生物随机游荡挑选安全空气格落点，避免在 ±16 立方体盲选地下实心岩层触发必败三维 A* 寻路。
     */
    public static Vec3 pickSafeAirStrollPos(PathfinderMob mob) {
        if (mob == null) {
            return null;
        }
        Level level = mob.level();
        RandomSource random = mob.getRandom();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int minY = level.getMinBuildHeight() + 2;
        int maxY = level.getMaxBuildHeight() - 2;
        for (int attempt = 0; attempt < 8; attempt++) {
            double tx = mob.getX() + (random.nextFloat() * 2.0F - 1.0F) * 16.0;
            double ty = mob.getY() + (random.nextFloat() * 2.0F - 1.0F) * 10.0;
            double tz = mob.getZ() + (random.nextFloat() * 2.0F - 1.0F) * 16.0;
            int iy = (int) Math.floor(ty);
            if (iy < minY || iy > maxY) {
                continue;
            }
            cursor.set((int) Math.floor(tx), iy, (int) Math.floor(tz));
            if (level.isLoaded(cursor) && level.isEmptyBlock(cursor)) {
                return new Vec3(tx, ty, tz);
            }
        }
        return null;
    }

    /**
     * 记录当前线程正在执行的全自动枪械调用上下文，避免在 Mixin 包内声明内部类或 lambda。
     */
    public static void setCurrentFullAutoCtx(Entity entity, Item gunItem, ItemStack stack, long token) {
        CURRENT_FULL_AUTO_CTX.set(new FullAutoCallCtx(entity, gunItem, stack, token));
    }

    /**
     * 清理当前线程的全自动枪械调用上下文。
     */
    public static void clearCurrentFullAutoCtx() {
        CURRENT_FULL_AUTO_CTX.remove();
    }

    /**
     * 包装全自动枪械延时步骤任务，校验会话令牌、存活与持枪状态后再执行回调。
     */
    public static Runnable wrapFullAutoAction(int tick, Runnable action) {
        FullAutoCallCtx ctx = CURRENT_FULL_AUTO_CTX.get();
        if (ctx == null) {
            return action;
        }
        return () -> {
            if (!canContinueFullAuto(ctx.entity, ctx.gunItem, ctx.stack, ctx.token, tick)) {
                return;
            }
            markFullAutoStepReady(ctx.entity, ctx.token);
            action.run();
        };
    }

    private static final class FullAutoCallCtx {
        final Entity entity;
        final Item gunItem;
        final ItemStack stack;
        final long token;

        FullAutoCallCtx(Entity entity, Item gunItem, ItemStack stack, long token) {
            this.entity = entity;
            this.gunItem = gunItem;
            this.stack = stack;
            this.token = token;
        }
    }

    /**
     * 清空服务端运行时态，防止重载或换存档残留。
     */
    public static void clearRuntimeState() {
        ACTIVE_FULL_AUTO.clear();
        ACTIVE_FORTUNE_ROLLS.clear();
    }

    /**
     * 清除单个玩家的全自动连射令牌（下线或死亡时调用）。
     */
    public static void clearFullAutoFor(Entity entity) {
        if (entity != null) {
            ACTIVE_FULL_AUTO.remove(entity.getUUID());
        }
    }

    /**
     * 尝试登记或继续一次全自动射击循环。
     * 若已有另一条仍在有效期内的连射循环正在运行，则返回 -1 表示忽略本次重复触发（根治连点叠加射速）。
     */
    public static long acquireFullAutoToken(Entity entity, Item gunItem, long currentGameTime, int intervalTicks) {
        if (entity == null || gunItem == null) {
            return -1L;
        }
        UUID id = entity.getUUID();
        FullAutoSession existing = ACTIVE_FULL_AUTO.get(id);
        if (existing != null
                && existing.gunItem == gunItem
                && currentGameTime < existing.expireAtTick) {
            return -1L;
        }
        long token = FULL_AUTO_SEQ.incrementAndGet();
        ACTIVE_FULL_AUTO.put(id, new FullAutoSession(token, gunItem, entity.level().dimension(), currentGameTime + intervalTicks + 2L));
        return token;
    }

    /**
     * 校验全自动延时回调是否仍为当前有效会话，且玩家存活、未切维度、仍按住且仍手持同把枪。
     */
    public static boolean canContinueFullAuto(Entity entity, Item gunItem, ItemStack stack, long token, int nextIntervalTicks) {
        if (entity == null || !entity.isAlive() || entity.isRemoved() || stack == null || stack.isEmpty()) {
            clearFullAutoFor(entity);
            return false;
        }
        if (!entity.getPersistentData().getBoolean("down")) {
            clearFullAutoFor(entity);
            return false;
        }
        FullAutoSession session = ACTIVE_FULL_AUTO.get(entity.getUUID());
        if (session == null || session.token != token || session.gunItem != gunItem) {
            return false;
        }
        if (!entity.level().dimension().equals(session.dimension)) {
            ACTIVE_FULL_AUTO.remove(entity.getUUID(), session);
            return false;
        }
        if (entity instanceof LivingEntity living) {
            boolean holding = living.getMainHandItem() == stack
                    || living.getOffhandItem() == stack
                    || living.getMainHandItem().is(gunItem)
                    || living.getOffhandItem().is(gunItem);
            if (!holding) {
                ACTIVE_FULL_AUTO.remove(entity.getUUID(), session);
                return false;
            }
        }
        // 刷新有效期并允许下一次递归直接放行
        session.expireAtTick = entity.level().getGameTime() + nextIntervalTicks + 2L;
        return true;
    }

    /**
     * 延长已确认合法的递归连射令牌，使紧随其后的 execute 调用不会被当成外部连点拦截。
     */
    public static void markFullAutoStepReady(Entity entity, long token) {
        if (entity == null) {
            return;
        }
        FullAutoSession session = ACTIVE_FULL_AUTO.get(entity.getUUID());
        if (session != null && session.token == token) {
            session.expireAtTick = 0L;
        }
    }

    /**
     * 启动一次命运眷顾（FortunesFavor）三槽老虎机滚动，仅占用 1 个状态条目替代 193 个延时任务。
     */
    public static void startFortunesFavorRoll(ServerLevel level, Entity entity, ItemStack stack) {
        if (level == null || entity == null || stack == null || stack.isEmpty()) {
            return;
        }
        // 避免同一实体重复叠加多个滚轮
        ACTIVE_FORTUNE_ROLLS.removeIf(s -> s.entityUuid.equals(entity.getUUID()) && s.stack == stack);
        ACTIVE_FORTUNE_ROLLS.add(new FortuneRollState(level.dimension(), entity.getUUID(), stack));
        SoundEvent spinSound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("terramity", "fortune_slots"));
        if (spinSound != null) {
            level.playSound(null, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), spinSound, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    /**
     * 每服务端 tick 驱动命运眷顾滚轮状态机。
     */
    public static void tickWave3(MinecraftServer server) {
        if (server == null || ACTIVE_FORTUNE_ROLLS.isEmpty()) {
            return;
        }
        Iterator<FortuneRollState> it = ACTIVE_FORTUNE_ROLLS.iterator();
        while (it.hasNext()) {
            FortuneRollState state = it.next();
            ServerLevel level = server.getLevel(state.dimension);
            if (level == null || state.stack.isEmpty()) {
                ACTIVE_FORTUNE_ROLLS.remove(state);
                continue;
            }
            Entity entity = level.getEntity(state.entityUuid);
            if (entity == null || !entity.isAlive()) {
                ACTIVE_FORTUNE_ROLLS.remove(state);
                continue;
            }
            state.tick++;
            if (state.tick <= 40) {
                SlotNum1MathProcedure.execute(state.stack);
            }
            if (state.tick <= 60) {
                SlotNum2MathProcedure.execute(state.stack);
            }
            if (state.tick <= 90) {
                SlotNum3MathProcedure.execute(state.stack);
            }
            if (state.tick == 41) {
                playFortuneSlotStopSound(level, entity, state.stack.getOrCreateTag().getDouble("slotnum1"));
            } else if (state.tick == 61) {
                playFortuneSlotStopSound(level, entity, state.stack.getOrCreateTag().getDouble("slotnum2"));
            } else if (state.tick == 91) {
                playFortuneSlotStopSound(level, entity, state.stack.getOrCreateTag().getDouble("slotnum3"));
                ACTIVE_FORTUNE_ROLLS.remove(state);
            }
        }
    }

    private static void playFortuneSlotStopSound(ServerLevel level, Entity entity, double slotVal) {
        String soundPath;
        if (slotVal == 0.0) {
            soundPath = "bomb";
        } else if (slotVal == 1.0) {
            soundPath = "cherry";
        } else if (slotVal == 2.0) {
            soundPath = "bell";
        } else {
            soundPath = "chaching";
        }
        SoundEvent se = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("terramity", soundPath));
        if (se != null) {
            level.playSound(null, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), se, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    /**
     * 检查 Boss 附近指定半径内是否仍有除 exclude 之外存活的非创造、非旁观玩家。
     */
    public static boolean hasOtherAliveCombatPlayerNearby(LevelAccessor world, Vec3 center, double radius, Entity exclude) {
        if (world == null || center == null) {
            return false;
        }
        AABB box = new AABB(center, center).inflate(radius);
        for (Player player : world.getEntitiesOfClass(Player.class, box)) {
            if (player == exclude) {
                continue;
            }
            if (player.isAlive() && !player.isRemoved()
                    && !TmBugfixHelpers.isCreativeSafe(player)
                    && !TmBugfixHelpers.isSpectatorSafe(player)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 仅向指定玩家发送原版停音数据包，避免多人生存中一人的陶笛/传送笛打断全服玩家音效。
     */
    public static void stopSoundForPlayer(Entity entity, ResourceLocation soundId) {
        if (entity instanceof ServerPlayer serverPlayer && soundId != null) {
            serverPlayer.connection.send(new ClientboundStopSoundPacket(soundId, null));
        }
    }

    /**
     * 向坐标周围指定距离内的玩家停止指定音效（用于无玩家参数的旧过程签名如 CancelOcarinaSoundsProcedure）。
     */
    public static void stopSoundForNearbyPlayers(LevelAccessor world, double x, double y, double z, double radius, ResourceLocation soundId) {
        if (!(world instanceof ServerLevel serverLevel) || soundId == null) {
            return;
        }
        ClientboundStopSoundPacket packet = new ClientboundStopSoundPacket(soundId, null);
        AABB box = new AABB(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius);
        for (ServerPlayer sp : serverLevel.getEntitiesOfClass(ServerPlayer.class, box)) {
            sp.connection.send(packet);
        }
    }

    /**
     * 安全播放服务端音效（自动判空 SoundEvent）。
     */
    public static void playSoundServer(LevelAccessor world, double x, double y, double z, ResourceLocation soundId, SoundSource source, float volume, float pitch) {
        if (!world.isClientSide() && world instanceof Level level) {
            SoundEvent se = ForgeRegistries.SOUND_EVENTS.getValue(soundId);
            if (se != null) {
                level.playSound(null, BlockPos.containing(x, y, z), se, source, volume, pitch);
            }
        }
    }

    private static final class FullAutoSession {
        final long token;
        final Item gunItem;
        final ResourceKey<Level> dimension;
        volatile long expireAtTick;

        FullAutoSession(long token, Item gunItem, ResourceKey<Level> dimension, long expireAtTick) {
            this.token = token;
            this.gunItem = gunItem;
            this.dimension = dimension;
            this.expireAtTick = expireAtTick;
        }
    }

    private static final class FortuneRollState {
        final ResourceKey<Level> dimension;
        final UUID entityUuid;
        final ItemStack stack;
        int tick;

        FortuneRollState(ResourceKey<Level> dimension, UUID entityUuid, ItemStack stack) {
            this.dimension = dimension;
            this.entityUuid = entityUuid;
            this.stack = stack;
        }
    }
}
