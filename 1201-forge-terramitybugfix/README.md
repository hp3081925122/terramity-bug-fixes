# Terramity Bug Fixes（泰拉秘境 Bug 修复补丁）

针对 Minecraft **1.20.1 Forge** 模组 **Terramity (`>= 0.9.8`)** 的独立外部修复与性能优化补丁模组。  
本补丁基于对原模组全部 **2,267 个顶层类**的逐批源码/字节码深度审计以及 CurseForge / Modrinth 社区长期高频反馈构建，采用纯外部 Mixin、数据包与高优先级内置资源包实现，**不修改原模组 JAR 文件**，且在最大限度保留原玩法设计的前提下根治崩溃、提权、刷物、坏档、卡服与渲染暴跌问题。

## 环境要求

- **Minecraft**：`1.20.1`
- **Forge**：`>= 47.0.0`
- **Terramity**：`>= 0.9.8`（及 Terramity 自身必需前置：Curios API、GeckoLib、Patchouli、Caelus API）
- **双端安装**：建议服务端与客户端同时安装（客户端提供着色器缓存、盔甲模型缓存、HUD 覆盖层短路与高优先级资源/语言修复；服务端提供全部逻辑、稳定性、性能与数据包修复）。

## 核心修复一览

### 1. 严重崩溃、提权、刷物与存档破坏修复
- **状态效果与饰品坏档根治**：40 件 Curios 饰品与 `FlippedGravity`/`EntityAttacking` 改用标准瞬态属性修饰符，禁用登录扣属性脚本并自动自愈旧存档中损坏的血量上限、负跨步高度与异常重力（`0.02` 或负值）。
- **提权与崩溃漏洞修复**：修复 `UniversalTranscendence` 将冒险模式/续期生存玩家永久提权为创造模式；修复 `DivineFlight` 永久留存创造飞行；修复 `MortalFlight` 对非玩家实体必发 NPE、`Hexed` 偏移查询 NPE、`Immunity` 并发修改异常（CME）。
- **网络与便携容器加固**：加固 9 个 C2S 网络包权限校验；修复 `AmmoBag`/`BloodContract`/`OcarinaOfPower` 同步无 `"Inventory"` 键 NBT 时必发 NPE 崩端；补齐服务端丢弃关闭便携界面；修复 `TerramityModGameRules` 与 `TerramityModCompostableItems` 启动并发竞态。
- **战斗与道具刷物/误删修复**：修复 `Gob` 击杀事件误删击杀者玩家；修复 `TimeObtain` 改副本无限刷时之乐谱；修复 `FatefulCoin` 受伤双倍 2.25× 叠乘；修复 `FragileDivinity` 绕过图腾与免疫直接致死；修复 `CardboardPopUpFort` 无限刷梯子与吞容器；修复 `SlotMachine` 吞 NBT/永锁；修复 `ChronoseraphClock` 第 2 天起永久倒拨世界时间。

### 2. 服务端 TPS 与客户端 FPS 性能优化
- **冥渊地牢 2 FPS 根治**：通过 `RegisterShadersEvent` 缓存 `ChthonianVoid` 与 `MoonstoneLamp` 自定义着色器并启用同类邻面剔除；缓存 14 套（43 部件）自定义盔甲模型；为全部 6 个客户端 HUD 覆盖层添加前置短路避免空跑 66 次/帧 GL 状态切换。
- **Boss 战与百万级扫描优化**：用区块段调色板扫描替代 Circe/Merlin（204 万格）与 TrialGuardian（97 万格）同步扫描；用原生粒子与方块实体替代 5 种 Boss 冲击波的数千条命令解析；分批/保护 `SupernovaExplosion`（原单 tick 49 万格）与 `MoondrillCannon`（原无硬度检查挖穿基岩）。
- **高频空转与队列防雪崩**：加固 `TerramityMod.workQueue`；消除 6 种弹射物每 tick 灌入队列与 36 种弹射物永久存活泄漏；缓存全部 12 种 Terramity 附魔的 `EnchantmentCategory#canEnchant`；消除仙灵罐、尖刺、冥河之血、暗影步与实体动画工厂高频空转。

### 3. 兼容、刷怪、Boss 流程与本地化
- **弹药与挖掘兼容**：修复 43 处枪械/仙灵瓶装弹严格匹配 NBT 导致与 Create: Destroy 等模组冲突的问题；扩展 `MoonstoneLamp` 与全部 4 阶高阶矿（含 `PlusThreeOrBetter`）挖掘判定以兼容匠魂、Tetra、Mekanism 等模块化工具；补齐 159 个方块的 `MapColor`、`cosmic_ore` 战利品表、还原原版 `hoglin` 掉落并修复 7 条断链进度。
- **刷怪与 Boss 健壮性**：补齐 `Thunker`/`Uvogre` 和平模式检查与仙灵/地精/食人魔局部密度上限；修复超级/究极嗅探兽与巫师双人组死亡变身重入、重启永久无敌隐身软锁与多人联机误清 Boss；修正 18 个技能实体误标 `MONSTER` 及 81 实体超大追踪半径。
- **高优先级客户端资源与本地化**：内置 `Pack.Position.TOP` 覆盖包，修复 3 个损坏 JSON（含 Patchouli `credits.json`）、15 个弹射物模型、缺失粒子贴图及 `zh_cn` 两把枪名称颠倒；将硬编码英文 Tooltip、聊天提示与容器名转为可翻译键。

## 配置文件说明

配置文件位于 `config/terramitybugfix-common.toml` 与 `config/terramitybugfix-client.toml`，所有高影响修复、刷怪密度上限与渲染优化均支持独立开关，详情请查看配置文件注释与 [扫描与修复记录.md](扫描与修复记录.md)。
