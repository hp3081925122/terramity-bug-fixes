# Terramity Bug Fixes / 泰拉秘境 Bug 修复

<p align="center">
  <img src="curseforge/cf-project-icon.png" width="220" alt="Terramity Bug Fixes" />
</p>

**Terramity Bug Fixes** is a comprehensive external bug-fix, stability, and performance addon for **Terramity** (`>= 0.9.8`) on **Minecraft 1.20.1 (Forge)**, built from a full-class audit of all **2,267** classes in Terramity plus community issue reports.

**Terramity Bug Fixes（泰拉秘境 Bug 修复）** 是面向 Minecraft **1.20.1（Forge）** 模组 **《泰拉秘境》（Terramity，`>= 0.9.8`）** 的外部缺陷修复与性能优化附属模组，基于全量 **2,267** 个顶层类的分批深度审计与社区问题核验构建，不修改原模组 JAR。

---

## Project Modules / 版本目录

- `1201-forge-terramitybugfix` — Minecraft `1.20.1` (Forge, requires `terramity >= 0.9.8`)
  - Detailed audit & fix log: [1201-forge-terramitybugfix/扫描与修复记录.md](1201-forge-terramitybugfix/扫描与修复记录.md)
  - Module overview: [1201-forge-terramitybugfix/README.md](1201-forge-terramitybugfix/README.md)

---

## Key Highlights / 核心修复亮点

- **Permanent Attribute & Save Corruption Fix / 永久属性坏档根治**：40 Curios trinkets + `FlippedGravity` / `EntityAttacking` migrated to transient `AttributeModifier`s with automatic legacy-save healing (max health, negative step height, broken gravity).
- **Critical Crashes & Security / 崩溃、提权与刷物修复**：Fixed `UniversalTranscendence` Creative privilege escalation, `DivineFlight` permanent flight, `MortalFlight`/`Hexed`/`Immunity` crashes, 9 C2S packets, `AmmoBag`/`BloodContract`/`Ocarina` sync NPEs, `Gob` player deletion, `FatefulCoin` double multiplier, `FragileDivinity` bypass, `CardboardPopUpFort` dupe, `SlotMachine` lock/NBT loss, and `ChronoseraphClock` infinite time rewind.
- **2 FPS Chthonian Dungeon & TPS Optimization / 冥渊地牢 2 FPS 与卡服优化**：Cached `ChthonianVoid` & `MoonstoneLamp` shaders, 14 custom armor sets (43 parts), 6 HUD overlays, chunk-section palette Boss scans (Circe/Merlin/TrialGuardian), native Boss shockwave particles, `SupernovaExplosion` & `MoondrillCannon` protection, hardened `workQueue`, and projectile lifetime/dupe caps.
- **Compatibility, Bosses & TOP Built-in Override Pack / 兼容、Boss 稳定性与顶层客户端覆写包**：Fixed 43 strict-NBT gun/fairy reload checks (Create: Destroy compat), modular tool mining (Tinkers/Tetra/Mekanism), 159 block `MapColor`s, `cosmic_ore` loot, restored vanilla `hoglin` drops, 7 broken advancements, 18 non-mob entity categories, 81 entity tracking ranges, and bundled an always-enabled `Pack.Position.TOP` client resource pack fixing malformed JSONs, projectile models, particle textures, and localization.
