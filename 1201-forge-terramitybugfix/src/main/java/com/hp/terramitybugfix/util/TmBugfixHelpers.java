package com.hp.terramitybugfix.util;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.configuration.TerramityBossHealthConfigConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.fml.DistExecutor;

/**
 * Terramity Bug Fixes 核心公共辅助逻辑：
 * 涵盖安全游戏模式判定、无 NBT 污染读取、弹药按物品类型匹配、
 * 模块化工具挖掘等级兼容、Boss 原生冲击波执行与自然刷怪密度/群系校验。
 */
public final class TmBugfixHelpers {
    private static final CompoundTag READ_ONLY_EMPTY_TAG = new CompoundTag();

    private static final TagKey<Item> TAG_NETHERITE_TIER = ItemTags.create(new ResourceLocation("terramity", "netherite_tier"));
    private static final TagKey<Item> TAG_PLUS_ONE_TIER = ItemTags.create(new ResourceLocation("terramity", "plus_one_tier"));
    private static final TagKey<Item> TAG_PLUS_TWO_TIER = ItemTags.create(new ResourceLocation("terramity", "plus_two_tier"));
    private static final TagKey<Item> TAG_PLUS_THREE_TIER = ItemTags.create(new ResourceLocation("terramity", "plus_three_tier"));

    private static final TagKey<Block> TAG_NEEDS_NETHERITE_FORGE = BlockTags.create(new ResourceLocation("forge", "needs_netherite_tool"));
    private static final BlockState SYNTH_NETHERITE_PROBE = Blocks.ANCIENT_DEBRIS.defaultBlockState();

    /**
     * Terramity 中被误标为 MONSTER 的 18 个非怪物技能/光束/黑洞/炸弹功能实体 ID。
     */
    public static final Set<String> NON_MONSTER_UTILITY_ENTITY_IDS = Set.of(
            "spirit_bomb",
            "guided_energy_blast_projectile",
            "apparition",
            "decoy",
            "antimatter_supernova",
            "antimatter_bomb_entity",
            "crystal_heart_ring",
            "black_hole",
            "gaias_grace_ring",
            "shadowflame_ring",
            "holy_beam",
            "micro_black_hole",
            "black_hole_bomb_entity",
            "macro_black_hole_bomb_entity",
            "unholy_beam",
            "sniffer_kamehameha",
            "galick_gun",
            "final_kamehameha"
    );

    /**
     * Terramity 8 个 Boss 实体 ID，客户端追踪范围收敛为 10 区块（其余实体收敛为 8 区块）。
     */
    public static final Set<String> BOSS_ENTITY_IDS = Set.of(
            "gob",
            "super_sniffer",
            "ultra_sniffer",
            "trial_guardian",
            "virtue",
            "enchanter_merlin",
            "sorceress_circe",
            "gundalf"
    );

    private TmBugfixHelpers() {
    }

    /**
     * 只读安全读取 ItemStack NBT：无标签时返回共享空 CompoundTag，绝不向原 ItemStack 写入空 {}。
     */
    public static CompoundTag getTagReadOnly(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return READ_ONLY_EMPTY_TAG;
        }
        CompoundTag tag = stack.getTag();
        return tag != null ? tag : READ_ONLY_EMPTY_TAG;
    }

    /**
     * 按物品类型（而非严格 NBT 相等）检查玩家背包中是否持有指定弹药，修复空 {} NBT 导致无法装弹的问题。
     */
    public static boolean inventoryHasItemType(Inventory inventory, ItemStack target) {
        if (inventory == null || target == null || target.isEmpty()) {
            return false;
        }
        Item item = target.getItem();
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack s = inventory.items.get(i);
            if (!s.isEmpty() && s.is(item)) {
                return true;
            }
        }
        for (int i = 0; i < inventory.offhand.size(); i++) {
            ItemStack s = inventory.offhand.get(i);
            if (!s.isEmpty() && s.is(item)) {
                return true;
            }
        }
        for (int i = 0; i < inventory.armor.size(); i++) {
            ItemStack s = inventory.armor.get(i);
            if (!s.isEmpty() && s.is(item)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 双端安全判断实体是否为创造模式，不引用任何 net.minecraft.client 类。
     */
    public static boolean isCreativeSafe(Entity entity) {
        if (entity instanceof ServerPlayer sp) {
            return sp.gameMode.getGameModeForPlayer() == GameType.CREATIVE;
        }
        return entity instanceof Player p && p.isCreative();
    }

    /**
     * 双端安全判断实体是否为旁观模式，不引用任何 net.minecraft.client 类。
     */
    public static boolean isSpectatorSafe(Entity entity) {
        if (entity instanceof ServerPlayer sp) {
            return sp.gameMode.getGameModeForPlayer() == GameType.SPECTATOR;
        }
        return entity instanceof Player p && p.isSpectator();
    }

    /**
     * 双端安全判断实体是否为生存模式，不引用任何 net.minecraft.client 类。
     */
    public static boolean isSurvivalSafe(Entity entity) {
        if (entity instanceof ServerPlayer sp) {
            return sp.gameMode.getGameModeForPlayer() == GameType.SURVIVAL;
        }
        if (entity instanceof Player p) {
            return !p.isCreative() && !p.isSpectator() && p.mayBuild();
        }
        return false;
    }

    /**
     * 服务端安全触发复活图腾客户端动画，彻底避免专用服务端触发 NoClassDefFoundError。
     */
    public static void displayItemActivationSafe(ItemStack stack) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TmClientBridge.displayItemActivation(stack));
    }

    /**
     * 服务端安全转发 PhasingShaderProcedure 到客户端本地玩家处理器。
     */
    public static void handlePhasingShaderSafe(Entity entity) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TmClientBridge.handlePhasingShaderClient(entity));
    }

    /**
     * 兼容 Terramity 原生标签 + 匠魂/Tetra/通用机械等模块化或高阶模组工具的挖掘等级判定。
     * requiredLevel: 4 = 下界合金级（NetheriteOrBetter），5 = PlusOne（+1 阶），6 = PlusTwo（+2 阶）。
     */
    public static boolean canHarvestCustomTier(Entity entity, int requiredLevel) {
        if (!(entity instanceof LivingEntity living)) {
            return false;
        }
        ItemStack stack = living.getMainHandItem();
        if (stack.isEmpty()) {
            return false;
        }
        // 1. 始终先兼容 Terramity 原生工具标签，向下兼容整合包自定义标签配置
        if (requiredLevel <= 4 && stack.is(TAG_NETHERITE_TIER)) {
            return true;
        }
        if (requiredLevel <= 5 && stack.is(TAG_PLUS_ONE_TIER)) {
            return true;
        }
        if (requiredLevel <= 6 && stack.is(TAG_PLUS_TWO_TIER)) {
            return true;
        }
        if (stack.is(TAG_PLUS_THREE_TIER)) {
            return true;
        }

        // 2. 对于实现 TieredItem 的标准/模组镐类（如 Mekanism / MythicBotany / 其他扩展镐）
        if (stack.getItem() instanceof TieredItem tiered) {
            Tier tier = tiered.getTier();
            if (tier.getLevel() >= requiredLevel) {
                return true;
            }
            if (requiredLevel == 4) {
                // 通过 Forge TierSortingRegistry 判断是否排在 NETHERITE 或更高阶
                if (tier == Tiers.NETHERITE || TierSortingRegistry.getTiersLowerThan(tier).contains(Tiers.NETHERITE)) {
                    return true;
                }
            }
        }

        // 3. 对于匠魂（Tinkers' Construct）、Tetra、Mekanism 原子分解机等非 TieredItem 模块化工具：
        // 利用 isCorrectToolForDrops 探测其是否具备下界合金及以上采掘能力（通过原版远古残骸状态与 forge:needs_netherite_tool）。
        if (requiredLevel == 4) {
            return stack.isCorrectToolForDrops(SYNTH_NETHERITE_PROBE);
        }
        // 对于 PlusOne / PlusTwo 高阶矿石，除 Terramity 标签与 TieredItem level >= 5/6 外，
        // 若工具本身破坏速度极高且可挖掘下界合金级方块，则通过可采掘高阶标签探测；
        // 但为了不让普通下界合金镐直接跳过 Terramity 阶段进度，仅允许真实超越下界合金的工具放行：
        // 检测 TierSortingRegistry 中是否存在高于 NETHERITE 的自定义层级被工具满足。
        if (stack.isCorrectToolForDrops(SYNTH_NETHERITE_PROBE)) {
            List<Tier> sorted = TierSortingRegistry.getSortedTiers();
            int netheriteIdx = sorted.indexOf(Tiers.NETHERITE);
            if (netheriteIdx >= 0) {
                int targetIdx = netheriteIdx + (requiredLevel - 4);
                if (targetIdx < sorted.size()) {
                    TagKey<Block> higherTag = sorted.get(targetIdx).getTag();
                    if (higherTag != null && stack.getItem() instanceof TieredItem ti) {
                        return TierSortingRegistry.isCorrectTierForDrops(ti.getTier(), SYNTH_NETHERITE_PROBE)
                                && sorted.indexOf(ti.getTier()) >= targetIdx;
                    }
                }
            }
            // 对于非 TieredItem 模块化工具（如满级匠魂/Tetra 工具），若基础挖掘速度显著高于普通下界合金镐（9.0F -> PlusOne >= 11.0F, PlusTwo >= 13.0F, PlusThree >= 15.0F）
            // 或已通过高阶方块挖掘测试，则允许放行以防卡进度。
            if (!(stack.getItem() instanceof TieredItem)) {
                float speed = stack.getDestroySpeed(SYNTH_NETHERITE_PROBE);
                if (requiredLevel == 5 && speed >= 11.0F) {
                    return true;
                }
                if (requiredLevel == 6 && speed >= 13.0F) {
                    return true;
                }
                if (requiredLevel >= 7 && speed >= 15.0F) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 高性能且地形安全的原生 Boss 冲击波实现：
     * - 用单个按半径批次调度的任务替代每格 3 次命令解析；
     * - 完整保留扫击粒子、方块抛起视觉、目标伤害与垂直击飞（0.8）；
     * - 严格保护基岩、命令方块、任意 BlockEntity/容器、流体与可选高抗爆方块（如黑曜石），同时尊重原版 mobGriefing 游戏规则与 Terramity 配置。
     */
    public static void executeSafeShockwave(
            Level world,
            BlockPos center,
            int maxRadius,
            int damage,
            int tickStepMultiplier,
            double fallingYOffset,
            Class<? extends Entity> immuneClass,
            ResourceKey<DamageType> damageTypeKey
    ) {
        if (!(world instanceof ServerLevel serverLevel) || center == null || maxRadius < 2) {
            return;
        }
        int stepMul = Math.max(1, tickStepMultiplier);
        for (int radius = 2; radius <= maxRadius; radius++) {
            List<BlockPos> ring = buildRing(center, radius);
            if (ring.isEmpty()) {
                continue;
            }
            int delay = Math.max(1, radius * stepMul);
            TerramityMod.queueServerWork(delay, () -> runShockwaveRing(
                    serverLevel, ring, damage, fallingYOffset, immuneClass, damageTypeKey
            ));
        }
    }

    private static void runShockwaveRing(
            ServerLevel level,
            List<BlockPos> ring,
            int damage,
            double fallingYOffset,
            Class<? extends Entity> immuneClass,
            ResourceKey<DamageType> damageTypeKey
    ) {
        boolean allowGrief = Boolean.TRUE.equals(TerramityBossHealthConfigConfiguration.MOB_GRIEFING.get())
                && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        boolean protectHighRes = TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.waveEffectsProtectHighResistanceBlocks);
        DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(damageTypeKey));
        Set<Integer> hitEntityIds = new HashSet<>();

        for (BlockPos pos : ring) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            level.sendParticles(
                    ParticleTypes.SWEEP_ATTACK,
                    pos.getX() + 0.5,
                    pos.getY() + 1.1,
                    pos.getZ() + 0.5,
                    1,
                    0.0,
                    0.0,
                    0.0,
                    0.0
            );

            if (allowGrief) {
                BlockState state = level.getBlockState(pos);
                if (canShockwaveBreakBlock(level, pos, state, protectHighRes)) {
                    // 使用原版 FallingBlockEntity 构造向上抛起视觉，替代每格 /summon + /fill 两条命令
                    FallingBlockEntity falling = FallingBlockEntity.fall(level, pos, state);
                    if (falling != null) {
                        falling.setPos(pos.getX() + 0.5, pos.getY() + fallingYOffset, pos.getZ() + 0.5);
                        falling.setDeltaMovement(0.0, 0.2, 0.0);
                        falling.dropItem = false;
                    } else {
                        level.removeBlock(pos, false);
                    }
                }
            }

            AABB aabb = new AABB(pos).inflate(0.5);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, aabb)) {
                if (immuneClass != null && immuneClass.isInstance(target)) {
                    continue;
                }
                if (!target.isAlive() || !hitEntityIds.add(target.getId())) {
                    continue;
                }
                target.hurt(source, damage);
                Vec3 motion = target.getDeltaMovement();
                target.setDeltaMovement(motion.x, 0.8, motion.z);
                target.hurtMarked = true;
            }
        }
    }

    public static boolean canShockwaveBreakBlock(Level level, BlockPos pos, BlockState state, boolean protectHighResistance) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        // 严禁破坏不可破坏方块（基岩、命令方块、结构方块、末地传送门框架等）
        if (state.getDestroySpeed(level, pos) < 0.0F) {
            return false;
        }
        // 严禁破坏带方块实体或容器的方块（箱子、熔炉、告示牌、机械方块等）
        if (state.hasBlockEntity() || level.getBlockEntity(pos) instanceof Container) {
            return false;
        }
        // 保护高抗爆方块（黑曜石、哭泣的黑曜石、下界合金块、重生锚等爆炸抗性 >= 1200）
        if (protectHighResistance && state.getBlock().getExplosionResistance() >= 1200.0F) {
            return false;
        }
        // 额外保护凋灵/龙不可破坏标签方块
        if (state.is(BlockTags.WITHER_IMMUNE) || state.is(BlockTags.DRAGON_IMMUNE)) {
            return false;
        }
        return true;
    }

    private static List<BlockPos> buildRing(BlockPos center, int radius) {
        List<BlockPos> positions = new ArrayList<>();
        double minDist = radius - 0.5;
        double maxDist = radius + 0.5;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d >= minDist && d <= maxDist) {
                    positions.add(center.offset(dx, 0, dz));
                }
            }
        }
        return positions;
    }

    /**
     * 判断该群系是否属于不应自然刷怪的和平/特殊群系（蘑菇岛、深暗之域）。
     */
    public static boolean isExcludedSpawnBiome(LevelAccessor world, BlockPos pos) {
        Holder<Biome> biome = world.getBiome(pos);
        return biome.is(Biomes.MUSHROOM_FIELDS) || biome.is(Biomes.DEEP_DARK);
    }

    /**
     * 检查目标坐标附近半径内的同类实体是否已达到密度上限。
     */
    public static <T extends Entity> boolean isWithinDensityCap(
            LevelAccessor world,
            BlockPos pos,
            Class<T> entityClass,
            int cap
    ) {
        if (cap <= 0 || world == null || pos == null) {
            return true;
        }
        int radius = TmBugfixConfig.getCommonInt(TmBugfixConfig.COMMON.spawnDensityCheckRadius);
        AABB box = new AABB(pos).inflate(radius);
        return world.getEntitiesOfClass(entityClass, box, Entity::isAlive).size() < cap;
    }

    /**
     * 检查爆炸型弹射物是否允许破坏地形：同时尊重原版 mobGriefing 与 Terramity 的 ALLOW_TERRAMITY_EXPLOSIVES 游戏规则。
     */
    public static boolean canTerramityExplosiveBreakBlocks(LevelAccessor world) {
        if (world instanceof Level level) {
            GameRules rules = level.getGameRules();
            return rules.getBoolean(GameRules.RULE_MOBGRIEFING)
                    && rules.getBoolean(net.mcreator.terramity.init.TerramityModGameRules.ALLOW_TERRAMITY_EXPLOSIVES);
        }
        return false;
    }

    /**
     * 判断方块是否允许被 Terramity 爆炸弹射物（陨石/火箭弹）破坏：保护不可破坏方块与容器/方块实体。
     */
    public static boolean canExplosiveBreakBlock(LevelAccessor world, BlockPos pos, BlockState state) {
        if (state.isAir() || state.getDestroySpeed(world, pos) < 0.0F) {
            return false;
        }
        if (state.hasBlockEntity() || state.is(BlockTags.WITHER_IMMUNE)) {
            return false;
        }
        return true;
    }

    /**
     * 为绑定方块实体的容器菜单按 ServerPlayer 上下文解包战利品表（MCR-63）：
     * 仅对非旁观者 ServerPlayer 生效，避免后续槽位同步退化为 unpackLootTable(null)
     * 导致丢失玩家实体上下文、幸运加成与 GENERATE_LOOT 进度触发。
     */
    public static void unpackBoundContainerLootTable(
            @Nullable Inventory inv,
            @Nullable Level level,
            @Nullable BlockEntity boundBlockEntity,
            boolean canFallbackToCoords,
            int x,
            int y,
            int z
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            return;
        }
        if (inv == null || !(inv.player instanceof ServerPlayer serverPlayer) || serverPlayer.isSpectator()) {
            return;
        }
        BlockEntity target = boundBlockEntity;
        if (target == null && canFallbackToCoords && level != null && !level.isClientSide()) {
            BlockPos pos = new BlockPos(x, y, z);
            if (level.isLoaded(pos)) {
                target = level.getBlockEntity(pos);
            }
        }
        if (target instanceof RandomizableContainerBlockEntity rcbe && !rcbe.isRemoved()) {
            rcbe.unpackLootTable(serverPlayer);
        }
    }
}
