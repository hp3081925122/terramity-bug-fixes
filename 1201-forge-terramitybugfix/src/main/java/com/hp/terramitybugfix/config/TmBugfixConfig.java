package com.hp.terramitybugfix.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Terramity Bug Fixes 双端配置项：所有高影响修复与性能/刷怪上限均提供独立开关。
 */
public final class TmBugfixConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final Common COMMON;

    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    static {
        ForgeConfigSpec.Builder commonBuilder = new ForgeConfigSpec.Builder();
        COMMON = new Common(commonBuilder);
        COMMON_SPEC = commonBuilder.build();

        ForgeConfigSpec.Builder clientBuilder = new ForgeConfigSpec.Builder();
        CLIENT = new Client(clientBuilder);
        CLIENT_SPEC = clientBuilder.build();
    }

    private TmBugfixConfig() {
    }

    public static boolean getCommon(ForgeConfigSpec.BooleanValue value) {
        try {
            return value.get();
        } catch (IllegalStateException e) {
            return value.getDefault();
        }
    }

    public static int getCommonInt(ForgeConfigSpec.IntValue value) {
        try {
            return value.get();
        } catch (IllegalStateException e) {
            return value.getDefault();
        }
    }

    public static boolean getClient(ForgeConfigSpec.BooleanValue value) {
        try {
            return value.get();
        } catch (IllegalStateException e) {
            return value.getDefault();
        }
    }

    public static final class Common {
        public final ForgeConfigSpec.BooleanValue hardenWorkQueue;
        public final ForgeConfigSpec.BooleanValue fixCuriosAttributes;
        public final ForgeConfigSpec.BooleanValue repairCorruptedPlayerAttributesOnLogin;
        public final ForgeConfigSpec.BooleanValue fixGunAmmoNbtMatching;
        public final ForgeConfigSpec.BooleanValue fixReadOnlyNbtPollution;
        public final ForgeConfigSpec.BooleanValue optimizeWaveEffects;
        public final ForgeConfigSpec.BooleanValue waveEffectsProtectHighResistanceBlocks;
        public final ForgeConfigSpec.BooleanValue optimizeHighFreqBlockTicks;
        public final ForgeConfigSpec.BooleanValue optimizeGeoAnimationFactories;
        public final ForgeConfigSpec.BooleanValue fixSuperSnifferLightningSpawn;
        public final ForgeConfigSpec.BooleanValue fixSwordProjectileMultiHit;
        public final ForgeConfigSpec.BooleanValue fixExplosiveProjectileNullOwner;
        public final ForgeConfigSpec.BooleanValue fixCustomMiningTierCompat;
        public final ForgeConfigSpec.BooleanValue fixPeacefulAndDensitySpawning;
        public final ForgeConfigSpec.IntValue fairySpawnDensityCap;
        public final ForgeConfigSpec.IntValue gnomeSpawnDensityCap;
        public final ForgeConfigSpec.IntValue uvogreSpawnDensityCap;
        public final ForgeConfigSpec.IntValue spawnDensityCheckRadius;
        public final ForgeConfigSpec.BooleanValue allowNaturalMinibossesDespawn;
        public final ForgeConfigSpec.BooleanValue fixLocalization;

        // 第二轮全量深审新增开关
        public final ForgeConfigSpec.BooleanValue fixPotionAndEffectExploits;
        public final ForgeConfigSpec.BooleanValue hardenNetworkAndPortableInventories;
        public final ForgeConfigSpec.BooleanValue fixBlockAndMachineExploits;
        public final ForgeConfigSpec.BooleanValue fixExplosionsAndBossPerformance;
        public final ForgeConfigSpec.BooleanValue fixCombatCuriosAndProjectiles;

        Common(ForgeConfigSpec.Builder builder) {
            builder.push("stability");
            hardenWorkQueue = builder
                    .comment("加固 TerramityMod.workQueue，修复 tick<=0 永久泄漏、单任务异常崩溃主循环与停服残留。")
                    .define("hardenWorkQueue", true);
            fixCuriosAttributes = builder
                    .comment("将 Terramity 饰品由直接覆写玩家基础属性值改为 Curios 原生瞬态修饰符，并禁用登录扣属性脚本，修复永久掉血与跨步高度破坏。")
                    .define("fixCuriosAttributes", true);
            repairCorruptedPlayerAttributesOnLogin = builder
                    .comment("玩家登录时自动修复旧存档已被破坏的负值 STEP_HEIGHT_ADDITION、异常 ENTITY_GRAVITY（0.02 或负重力）与异常 MOVEMENT_SPEED 基础值。")
                    .define("repairCorruptedPlayerAttributesOnLogin", true);
            fixGunAmmoNbtMatching = builder
                    .comment("枪械装弹改为按物品类型匹配弹药，避免其他模组附加空 NBT 导致无法装弹。")
                    .define("fixGunAmmoNbtMatching", true);
            fixReadOnlyNbtPollution = builder
                    .comment("修复只读 getOrCreateTag()（含每帧弹药 HUD、陶笛、月光剑/囚禁之剑）向无 NBT 物品写入空 {} 标签的问题。")
                    .define("fixReadOnlyNbtPollution", true);
            fixSuperSnifferLightningSpawn = builder
                    .comment("为雷击转化超级嗅探兽/究极嗅探兽增加幂等锁并拦截致死雷击伤害，避免劈死或刷出多只 Boss。")
                    .define("fixSuperSnifferLightningSpawn", true);
            fixSwordProjectileMultiHit = builder
                    .comment("为英雄之剑、新月魔刃、月光引导剑与囚禁之剑剑气增加同 tick 命中去重与存活校验，防止异常多段秒杀与千次扫描卡顿。")
                    .define("fixSwordProjectileMultiHit", true);
            fixExplosiveProjectileNullOwner = builder
                    .comment("允许无主火箭弹与陨石弹射物正常引爆销毁，并统一令各类炸弹与技能爆炸尊重 ALLOW_TERRAMITY_EXPLOSIVES 与 mobGriefing 规则。")
                    .define("fixExplosiveProjectileNullOwner", true);
            fixCustomMiningTierCompat = builder
                    .comment("扩展高阶矿石/方块挖掘等级判定（含 PlusThreeOrBetter），兼容匠魂、Tetra、通用机械等模块化/模组工具。")
                    .define("fixCustomMiningTierCompat", true);
            fixLocalization = builder
                    .comment("将方块实体硬编码名称、容器标题、Boss Title、聊天提示与硬编码英文 Tooltip 转为可翻译键。")
                    .define("fixLocalization", true);
            fixPotionAndEffectExploits = builder
                    .comment("修复药水与状态效果高危缺陷：反转重力/攻击定身改瞬态修饰符、凡人飞行判空、超凡入圣提权创造、神圣飞行永久飞行、诅咒边缘 NPE、免疫 CME、电击/冥火节流、相位无敌与视角钳制。")
                    .define("fixPotionAndEffectExploits", true);
            hardenNetworkAndPortableInventories = builder
                    .comment("加固 9 个 C2S 网络包权限校验、GameRules 并发注册、弹药袋/血契/陶笛 readShareTag 空指针崩溃与服务端丢弃自动关闭界面。")
                    .define("hardenNetworkAndPortableInventories", true);
            fixBlockAndMachineExploits = builder
                    .comment("修复冥河之血 20Hz 计划刻与多格刷物、棱镜溶液音效粒子风暴、老虎机吞 NBT/永锁/256 指令、BE 同步与漏斗吞物、玻璃透视/遮光、盖亚百合崩碎、传送管/龙卷风、金地精/Boss 祭坛、纸板堡垒与垂滴叶。")
                    .define("fixBlockAndMachineExploits", true);
            fixExplosionsAndBossPerformance = builder
                    .comment("优化与保护超新星、月钻加农炮、月球爆炸、黑洞/微黑洞、元气弹、甘道夫转化及 Boss 死亡软锁/多人脱战/倍率公式与实体动画工厂。")
                    .define("fixExplosionsAndBossPerformance", true);
            fixCombatCuriosAndProjectiles = builder
                    .comment("修复战斗饰品漏洞（哥布林误删玩家、时之乐谱刷物、命运硬币双倍、脆弱神性、发散、复活饰品、二段跳/位移同步）、枪械全自动叠射速/附魔失效、弹射物泄漏与传送笛/时钟/空间消失。")
                    .define("fixCombatCuriosAndProjectiles", true);
            builder.pop();

            builder.push("performance");
            optimizeWaveEffects = builder
                    .comment("重写 5 种 Boss 冲击波，用原生粒子与方块实体替代数千次命令解析，同时保护基岩、命令方块与容器不被摧毁。")
                    .define("optimizeWaveEffects", true);
            waveEffectsProtectHighResistanceBlocks = builder
                    .comment("Boss 冲击波与大范围地形技能破坏地形时同时保护黑曜石等超高抗爆方块（爆炸抗性 >= 1200）。")
                    .define("waveEffectsProtectHighResistanceBlocks", true);
            optimizeHighFreqBlockTicks = builder
                    .comment("消除仙灵罐、尖刺、暗影步、冥河之血与月钻加农炮每刻高频发包/计划刻空转，并防止暗影步残留永久隐形方块。")
                    .define("optimizeHighFreqBlockTicks", true);
            optimizeGeoAnimationFactories = builder
                    .comment("优化 GeckoLib 护甲/物品/实体动画工厂，避免每 tick 复制非动画物品与 45 次无短路 instanceof 扫描。")
                    .define("optimizeGeoAnimationFactories", true);
            builder.pop();

            builder.push("spawning");
            fixPeacefulAndDensitySpawning = builder
                    .comment("补齐 Thunker 与 Uvogre 的和平模式校验、排除蘑菇岛/深暗之域，并限制仙灵/地精/食人魔局部堆怪密度。")
                    .define("fixPeacefulAndDensitySpawning", true);
            fairySpawnDensityCap = builder
                    .comment("检查半径内允许共存的同类仙灵上限（0 表示不限制）。")
                    .defineInRange("fairySpawnDensityCap", 6, 0, 64);
            gnomeSpawnDensityCap = builder
                    .comment("检查半径内允许共存的洞穴地精上限（0 表示不限制）。")
                    .defineInRange("gnomeSpawnDensityCap", 6, 0, 64);
            uvogreSpawnDensityCap = builder
                    .comment("检查半径内允许共存的食人魔（Uvogre）上限（0 表示不限制）。")
                    .defineInRange("uvogreSpawnDensityCap", 2, 0, 32);
            spawnDensityCheckRadius = builder
                    .comment("自然刷怪局部密度检查半径（格）。")
                    .defineInRange("spawnDensityCheckRadius", 32, 8, 96);
            allowNaturalMinibossesDespawn = builder
                    .comment("允许自然生成的普通精英怪（Duskrok、Hellrok、Megabite）在远离玩家后正常消失，避免永久占满怪物刷怪池（被命名/拴绳仍持久保留）。")
                    .define("allowNaturalMinibossesDespawn", true);
            builder.pop();
        }
    }

    public static final class Client {
        public final ForgeConfigSpec.BooleanValue cacheCustomBlockShaders;
        public final ForgeConfigSpec.BooleanValue cullAdjacentChthonianVoidFaces;
        public final ForgeConfigSpec.BooleanValue cacheArmorModels;
        public final ForgeConfigSpec.BooleanValue fixPhasingShaderConflict;
        public final ForgeConfigSpec.BooleanValue optimizeHudOverlays;

        Client(ForgeConfigSpec.Builder builder) {
            builder.push("rendering");
            cacheCustomBlockShaders = builder
                    .comment("缓存 Chthonian Void 与 Moonstone Lamp 自定义着色器，根治每帧重新编译 GLSL 导致的 2 FPS 暴跌与显存泄漏。")
                    .define("cacheCustomBlockShaders", true);
            cullAdjacentChthonianVoidFaces = builder
                    .comment("渲染 Chthonian Void 方块时剔除相邻同类方块之间的内部隐藏面，显著降低地牢渲染顶点数。")
                    .define("cullAdjacentChthonianVoidFaces", true);
            cacheArmorModels = builder
                    .comment("缓存 14 套自定义盔甲模型，消除每帧重复 bakeLayer 的开销。")
                    .define("cacheArmorModels", true);
            fixPhasingShaderConflict = builder
                    .comment("仅对本地玩家启用 Terramity 后处理着色器，且退出时仅关闭 Terramity 自身着色器，不破坏其他模组或旁观视角着色器。")
                    .define("fixPhasingShaderConflict", true);
            optimizeHudOverlays = builder
                    .comment("在 Terramity 的 6 个客户端 HUD 覆盖层条件不满足时提前短路，消除每帧无效 RenderSystem 状态切换与资源定位分配。")
                    .define("optimizeHudOverlays", true);
            builder.pop();
        }
    }
}
