**Terramity Bug Fixes** is a non-invasive bug-fix, stability, and performance addon for **Terramity**, resolving save corruption, crashes, privilege exploits, severe dungeon FPS drops, and server lag without changing intended gameplay balance.

## What It Fixes
- **Save Corruption & Crashes**: Fixes permanent player max-health, step-height, and gravity save corruption from trinkets and effects (with auto-healing for existing saves), fixes Creative-mode privilege escalation, portable container crashes, and combat/death handler crashes.
- **Dungeon FPS & Server TPS**: Fixes severe FPS drops in Chthonian Dungeons via shader/armor model caching and HUD short-circuiting, optimizes multi-million-block Boss scans and shockwave command spam, and prevents delayed-task and projectile leaks.
- **Bosses, Spawning & Exploits**: Fixes Boss phase duplication, restart invulnerability soft-locks, and multiplayer despawning; adds Peaceful and local spawn-density safeguards; prevents music-sheet/fort duping, Moondrill Bedrock breaking, and permanent world-time rewinds.
- **Compatibility, Maps & Loot**: Relaxes strict gun/fairy ammo NBT checks for better mod compatibility, enables modular tools on high-tier ores, adds map colors for 159 blocks, restores missing loot/advancements, and repairs explosion immunity against Creepers/TNT.
- **Client Resources & Localization**: Bundles a top-priority built-in resource pack fixing broken models, missing particle textures, malformed Patchouli JSON, swapped Chinese gun names, and hardcoded English tooltips/prompts.

All major fixes and caps are configurable in `terramitybugfix-common.toml` and `terramitybugfix-client.toml`.  
Source Code: https://github.com/hp3081925122/terramity-bug-fixes

---

**Terramity Bug Fixes（泰拉秘境 Bug 修复）** 是面向 **泰拉秘境（Terramity）** 的非侵入式漏洞修复与性能优化补丁模组，在不改动原版平衡的前提下修复坏档、崩服、提权漏洞、地牢暴跌帧率与服务端卡顿问题。

## 修复内容
- **属性坏档与高危崩溃**：根治饰品与状态效果永久篡改玩家最大生命、跨步高度与重力导致的坏档（并自动自愈旧存档），修复永久提权为创造模式、便携容器空指针及多项战斗/死亡崩溃。
- **地牢掉帧与服务端卡顿**：缓存冥渊地牢着色器与全部自定义盔甲模型并短路空闲 HUD 以解决地牢暴跌帧率，优化 Boss 百万格扫描与冲击波命令刷屏，并防止延迟队列与弹射物泄漏。
- **Boss、刷怪与恶性漏洞**：修复 Boss 变身复制、重启后永久无敌软锁与联机误消失，补齐和平模式与局部刷怪上限，封堵乐谱/纸箱堡垒刷物、月钻破基岩与时钟永久倒拨世界时间漏洞。
- **兼容、地图与战利品**：放宽枪械/仙灵装弹严格 NBT 匹配以提升模组兼容，高阶矿支持模块化工具，补齐 159 个方块的地图色、缺失战利品与断链进度，并修复爆炸免疫被苦力怕/TNT 穿透。
- **客户端资源与本地化**：内置高优先级覆盖资源包，修复损坏模型、缺失粒子贴图、报错的帕秋莉手册、简中枪械名称颠倒以及硬编码英文提示。

所有主要修复项与上限均可在 `terramitybugfix-common.toml` 与 `terramitybugfix-client.toml` 中独立配置。  
源码仓库：https://github.com/hp3081925122/terramity-bug-fixes
