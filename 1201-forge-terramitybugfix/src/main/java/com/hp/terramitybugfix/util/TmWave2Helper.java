package com.hp.terramitybugfix.util;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 第二轮 Wave 2 公共辅助类：
 * 1. 分帧限额方块销毁队列（防止超新星/黑洞单 tick 清空数十万格导致服务器卡死）；
 * 2. 临时方块（纸板堡垒、梯子、垂滴叶、暗影步）跟踪、防刷物与原流体还原；
 * 3. Boss 祭坛/雕像防连点锁；
 * 4. 原生 Boss Title 发包、原生合并物品堆生成与原生安全下落方块生成。
 */
public final class TmWave2Helper {
    private static final int DESTRUCTION_BUDGET_PER_TICK = 2048;

    private static final Map<ResourceKey<Level>, LongArrayFIFOQueue> PENDING_DESTRUCTIONS = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<Long, TempBlockRecord>> TEMP_BLOCKS = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<Long, Long>> ALTAR_LOCKS = new HashMap<>();

    private record TempBlockRecord(long expireTick, @Nullable BlockState restoreState) {
    }

    private TmWave2Helper() {
    }

    /**
     * 停服时彻底清理所有维度缓存，避免切档/重进世界残留状态。
     */
    public static void clearRuntimeState() {
        PENDING_DESTRUCTIONS.clear();
        TEMP_BLOCKS.clear();
        ALTAR_LOCKS.clear();
    }

    /**
     * 将球形/椭球形大范围销毁区域加入分帧限额队列，每 tick 最多清理 2048 格。
     * 严格跳过空气、不可破坏方块（基岩/传送门框架/命令方块）、凋灵/龙免疫方块及带方块实体/容器的方块。
     */
    public static void enqueueSphereDestruction(ServerLevel level, double cx, double cy, double cz, int hRadius, int vRadius) {
        if (level == null || hRadius <= 0 || vRadius <= 0) {
            return;
        }
        LongArrayFIFOQueue queue = PENDING_DESTRUCTIONS.computeIfAbsent(level.dimension(), k -> new LongArrayFIFOQueue(4096));
        int baseX = (int) Math.floor(cx);
        int baseY = (int) Math.floor(cy);
        int baseZ = (int) Math.floor(cz);
        int minY = Math.max(level.getMinBuildHeight(), baseY - vRadius);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, baseY + vRadius);
        double invHSq = 1.0 / ((double) hRadius * hRadius);
        double invVSq = 1.0 / ((double) vRadius * vRadius);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int y = maxY; y >= minY; y--) {
            double dy = y - baseY;
            double dyNorm = dy * dy * invVSq;
            if (dyNorm > 1.0) {
                continue;
            }
            for (int dx = -hRadius; dx <= hRadius; dx++) {
                double dxNorm = dx * dx * invHSq;
                if (dxNorm + dyNorm > 1.0) {
                    continue;
                }
                for (int dz = -hRadius; dz <= hRadius; dz++) {
                    if (dxNorm + dyNorm + (dz * dz * invHSq) > 1.0) {
                        continue;
                    }
                    cursor.set(baseX + dx, y, baseZ + dz);
                    if (!level.isLoaded(cursor)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(cursor);
                    if (isProtectedFromMassDestruction(level, cursor, state)) {
                        continue;
                    }
                    queue.enqueue(cursor.asLong());
                }
            }
        }
    }

    /**
     * 判断方块是否应受到保护（空气、不可破坏方块、容器/方块实体、凋灵与末影龙免疫标签）。
     */
    public static boolean isProtectedFromMassDestruction(Level level, BlockPos pos, BlockState state) {
        if (state.isAir()) {
            return true;
        }
        if (state.getDestroySpeed(level, pos) < 0.0F) {
            return true;
        }
        if (state.hasBlockEntity() || level.getBlockEntity(pos) instanceof Container) {
            return true;
        }
        return state.is(BlockTags.WITHER_IMMUNE) || state.is(BlockTags.DRAGON_IMMUNE);
    }

    /**
     * 在每 tick 末尾分帧执行待清理队列，并定期清扫过期的临时方块与祭坛锁条目。
     */
    public static void tickDelayedDestructions(@Nullable MinecraftServer server) {
        if (server == null) {
            return;
        }
        if (!PENDING_DESTRUCTIONS.isEmpty()) {
            int remaining = DESTRUCTION_BUDGET_PER_TICK;
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            Iterator<Map.Entry<ResourceKey<Level>, LongArrayFIFOQueue>> it = PENDING_DESTRUCTIONS.entrySet().iterator();
            while (it.hasNext() && remaining > 0) {
                Map.Entry<ResourceKey<Level>, LongArrayFIFOQueue> entry = it.next();
                ServerLevel level = server.getLevel(entry.getKey());
                LongArrayFIFOQueue queue = entry.getValue();
                if (level == null || queue.isEmpty()) {
                    it.remove();
                    continue;
                }
                while (!queue.isEmpty() && remaining > 0) {
                    cursor.set(queue.dequeueLong());
                    if (!level.isLoaded(cursor)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(cursor);
                    if (isProtectedFromMassDestruction(level, cursor, state)) {
                        continue;
                    }
                    // 使用 flag=2 通知客户端同步，避免数十万格级联邻居更新卡死主线程
                    level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                    remaining--;
                }
                if (queue.isEmpty()) {
                    it.remove();
                }
            }
        }

        // 每 200 tick 清理一次已过期的临时方块与祭坛锁缓存，避免长驻内存增长
        if ((server.getTickCount() & 255) == 0) {
            cleanupExpiredEntries(server);
        }
    }

    private static void cleanupExpiredEntries(MinecraftServer server) {
        Iterator<Map.Entry<ResourceKey<Level>, Map<Long, TempBlockRecord>>> tempIt = TEMP_BLOCKS.entrySet().iterator();
        while (tempIt.hasNext()) {
            Map.Entry<ResourceKey<Level>, Map<Long, TempBlockRecord>> e = tempIt.next();
            ServerLevel level = server.getLevel(e.getKey());
            if (level == null) {
                tempIt.remove();
                continue;
            }
            long now = level.getGameTime();
            e.getValue().entrySet().removeIf(r -> now > r.getValue().expireTick());
            if (e.getValue().isEmpty()) {
                tempIt.remove();
            }
        }

        Iterator<Map.Entry<ResourceKey<Level>, Map<Long, Long>>> lockIt = ALTAR_LOCKS.entrySet().iterator();
        while (lockIt.hasNext()) {
            Map.Entry<ResourceKey<Level>, Map<Long, Long>> e = lockIt.next();
            ServerLevel level = server.getLevel(e.getKey());
            if (level == null) {
                lockIt.remove();
                continue;
            }
            long now = level.getGameTime();
            e.getValue().entrySet().removeIf(r -> now >= r.getValue());
            if (e.getValue().isEmpty()) {
                lockIt.remove();
            }
        }
    }

    /**
     * 登记由技能生成的临时方块（纸板堡垒、梯子、垂滴叶、暗影步方块），记录过期时间与待还原原状态。
     */
    public static void markTemporaryBlock(ServerLevel level, BlockPos pos, int ttlTicks, @Nullable BlockState restoreState) {
        long expire = level.getGameTime() + Math.max(20, ttlTicks) + 40L;
        TEMP_BLOCKS.computeIfAbsent(level.dimension(), k -> new HashMap<>())
                .put(pos.asLong(), new TempBlockRecord(expire, restoreState));
    }

    public static boolean isTemporaryBlock(ServerLevel level, BlockPos pos) {
        Map<Long, TempBlockRecord> map = TEMP_BLOCKS.get(level.dimension());
        if (map == null) {
            return false;
        }
        TempBlockRecord rec = map.get(pos.asLong());
        if (rec == null) {
            return false;
        }
        if (level.getGameTime() > rec.expireTick()) {
            map.remove(pos.asLong());
            return false;
        }
        return true;
    }

    /**
     * 消耗临时方块记录并返回应还原的方块状态（默认空气；若原本覆盖了水/岩浆则还原原流体状态）。
     */
    public static BlockState consumeRestoreState(ServerLevel level, BlockPos pos) {
        Map<Long, TempBlockRecord> map = TEMP_BLOCKS.get(level.dimension());
        if (map == null) {
            return Blocks.AIR.defaultBlockState();
        }
        TempBlockRecord rec = map.remove(pos.asLong());
        if (rec == null || rec.restoreState() == null) {
            return Blocks.AIR.defaultBlockState();
        }
        return rec.restoreState();
    }

    /**
     * 尝试获取祭坛/雕像位置防连点锁，返回 true 表示成功上锁，false 表示正在冷却中。
     */
    public static boolean tryAcquireAltarLock(ServerLevel level, BlockPos pos, int lockTicks) {
        long now = level.getGameTime();
        Map<Long, Long> map = ALTAR_LOCKS.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        long key = pos.asLong();
        Long unlockAt = map.get(key);
        if (unlockAt != null && now < unlockAt) {
            return false;
        }
        map.put(key, now + lockTicks);
        return true;
    }

    /**
     * 使用原生协议包向附近玩家发送 Boss 标题与副标题，支持多语言本地化且消除 /title 命令解析开销。
     */
    public static void sendBossTitle(
            ServerLevel level,
            double x,
            double y,
            double z,
            double radius,
            String titleKey,
            String titleFallback,
            String subtitleKey,
            String subtitleFallback
    ) {
        boolean localize = TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixLocalization);
        Component title = localize ? Component.translatable(titleKey) : Component.literal(titleFallback);
        Component subtitle = localize ? Component.translatable(subtitleKey) : Component.literal(subtitleFallback);
        AABB box = new AABB(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
            player.connection.send(new ClientboundSetTitleTextPacket(title));
            player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        }
    }

    /**
     * 使用原生 Java API 将大量掉落物按最大堆叠数合并为最少数量的 ItemEntity 生成，替代数百次 /summon 或逐个生成。
     */
    public static void spawnMergedItemStack(
            ServerLevel level,
            double x,
            double y,
            double z,
            ItemStack template,
            int totalCount,
            int pickupDelay
    ) {
        if (template == null || template.isEmpty() || totalCount <= 0) {
            return;
        }
        int maxStack = Math.max(1, template.getMaxStackSize());
        int remaining = totalCount;
        while (remaining > 0) {
            int batch = Math.min(remaining, maxStack);
            ItemStack stack = template.copy();
            stack.setCount(batch);
            ItemEntity entity = new ItemEntity(level, x, y, z, stack);
            entity.setPickUpDelay(pickupDelay);
            level.addFreshEntity(entity);
            remaining -= batch;
        }
    }

    /**
     * 使用原生 Java API 生成自定义方块状态与初速度的 FallingBlockEntity，彻底替代 /summon minecraft:falling_block。
     */
    public static void spawnSafeFallingBlock(
            ServerLevel level,
            double x,
            double y,
            double z,
            BlockState state,
            Vec3 motion,
            boolean cancelDrop
    ) {
        if (level == null || state == null || state.isAir()) {
            return;
        }
        FallingBlockEntity fbe = EntityType.FALLING_BLOCK.create(level);
        if (fbe == null) {
            return;
        }
        CompoundTag nbt = new CompoundTag();
        nbt.put("BlockState", NbtUtils.writeBlockState(state));
        nbt.putInt("Time", 1);
        nbt.putBoolean("DropItem", false);
        nbt.putBoolean("CancelDrop", cancelDrop);
        nbt.putUUID("UUID", UUID.randomUUID());
        fbe.load(nbt);
        fbe.setPos(x, y, z);
        fbe.xo = x;
        fbe.yo = y;
        fbe.zo = z;
        fbe.setDeltaMovement(motion);
        level.addFreshEntity(fbe);
    }
}
