package com.hp.terramitybugfix.util;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.world.level.material.MapColor;

/**
 * 159 个缺失 MapColor 的 Terramity 方块类到贴图采样地图色的静态映射表。
 */
public final class TmMapColorTable {
    private static final Map<String, MapColor> COLORS = new HashMap<>(256);

    static {
        COLORS.put("net.mcreator.terramity.block.AccursedLampBlock", MapColor.COLOR_GREEN);
        COLORS.put("net.mcreator.terramity.block.AmethystBlockBlock", MapColor.COLOR_PURPLE);
        COLORS.put("net.mcreator.terramity.block.AntimatterBombBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.ArtificialBloodDisplayBlock", MapColor.NETHER);
        COLORS.put("net.mcreator.terramity.block.ArtificialLavaDisplayBlock", MapColor.TERRACOTTA_ORANGE);
        COLORS.put("net.mcreator.terramity.block.ArtificialRainbowDisplayBlock", MapColor.METAL);
        COLORS.put("net.mcreator.terramity.block.ArtificialWaterDisplayBlock", MapColor.COLOR_BLUE);
        COLORS.put("net.mcreator.terramity.block.BatteryBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.BedrockBlackMatterOreBlock", MapColor.COLOR_GRAY);
        COLORS.put("net.mcreator.terramity.block.BlackHoleBombBlock", MapColor.COLOR_BLACK);
        COLORS.put("net.mcreator.terramity.block.BlackWarpPipeBlock", MapColor.COLOR_BLACK);
        COLORS.put("net.mcreator.terramity.block.BlankVoidBlock", MapColor.COLOR_BLACK);
        COLORS.put("net.mcreator.terramity.block.BlueFairyJarBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.BlueWarpPipeBlock", MapColor.COLOR_BLUE);
        COLORS.put("net.mcreator.terramity.block.CardboardBlockBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.CardboardBoxBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.CardboardBoxMarkedBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.CardboardSlabBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.CardboardStairsBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.ChiseledDungeonBlockBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.ChiseledIgneostoneBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.ChiseledNyxiumPanellingBlock", MapColor.TERRACOTTA_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.ChiseledVoidBlockBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.ConductiteBlockBlock", MapColor.TERRACOTTA_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.CosmiliteBlockBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.CrackedDungeonBricksBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.CrackedDungeonTilesBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.CrumbledDungeonBricksBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.CthonianVoidBlock", MapColor.STONE);
        COLORS.put("net.mcreator.terramity.block.CthonicLampBlock", MapColor.CRIMSON_HYPHAE);
        COLORS.put("net.mcreator.terramity.block.DaemoniumBlockBlock", MapColor.DEEPSLATE);
        COLORS.put("net.mcreator.terramity.block.DaemoniumBricksBlock", MapColor.DEEPSLATE);
        COLORS.put("net.mcreator.terramity.block.DaemoniumGlassBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.DaemoniumOreBlock", MapColor.WARPED_HYPHAE);
        COLORS.put("net.mcreator.terramity.block.DaemoniumPlatingBlock", MapColor.TERRACOTTA_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.DaemoniumPlatingSlabBlock", MapColor.TERRACOTTA_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.DaemoniumPlatingStairsBlock", MapColor.TERRACOTTA_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.DaemoniumSlabBlock", MapColor.DEEPSLATE);
        COLORS.put("net.mcreator.terramity.block.DaemoniumStairsBlock", MapColor.DEEPSLATE);
        COLORS.put("net.mcreator.terramity.block.DarkDungeonBlockBlock", MapColor.COLOR_GRAY);
        COLORS.put("net.mcreator.terramity.block.DeepslateDimliteOreBlock", MapColor.TERRACOTTA_CYAN);
        COLORS.put("net.mcreator.terramity.block.DeepslateIridescentOreBlock", MapColor.DEEPSLATE);
        COLORS.put("net.mcreator.terramity.block.DeepslateIridiumOreBlock", MapColor.DEEPSLATE);
        COLORS.put("net.mcreator.terramity.block.DeepslateSapphireOreBlock", MapColor.TERRACOTTA_CYAN);
        COLORS.put("net.mcreator.terramity.block.DeepslateTopazOreBlock", MapColor.DEEPSLATE);
        COLORS.put("net.mcreator.terramity.block.DimliteBlockBlock", MapColor.WARPED_NYLIUM);
        COLORS.put("net.mcreator.terramity.block.DungeonBlockBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.DungeonBlockSlabBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.DungeonBlockStairsBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.DungeonBrickSlabBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.DungeonBrickStairsBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.DungeonBrickWallBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.DungeonGlassBlock", MapColor.COLOR_BLACK);
        COLORS.put("net.mcreator.terramity.block.DungeonPillarBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.DungeonTileSlabBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.DungeonTileStairsBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.EmbeddedSwordBlock", MapColor.STONE);
        COLORS.put("net.mcreator.terramity.block.EndCosmiliteOreBlock", MapColor.METAL);
        COLORS.put("net.mcreator.terramity.block.EndIridiumOreBlock", MapColor.TERRACOTTA_WHITE);
        COLORS.put("net.mcreator.terramity.block.EndOnyxOreBlock", MapColor.TERRACOTTA_WHITE);
        COLORS.put("net.mcreator.terramity.block.ExodiumBlockBlock", MapColor.WARPED_HYPHAE);
        COLORS.put("net.mcreator.terramity.block.FairystoneBlock", MapColor.COLOR_BLACK);
        COLORS.put("net.mcreator.terramity.block.GaianiteClusterOreBlock", MapColor.TERRACOTTA_CYAN);
        COLORS.put("net.mcreator.terramity.block.GnomeStatueBlock", MapColor.STONE);
        COLORS.put("net.mcreator.terramity.block.GoldenGnomeStatueBlock", MapColor.GOLD);
        COLORS.put("net.mcreator.terramity.block.GrateBlock", MapColor.STONE);
        COLORS.put("net.mcreator.terramity.block.GreenFairyJarBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.GuardiansPadlockBlock", MapColor.TERRACOTTA_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.GunsmithStationBlock", MapColor.WARPED_HYPHAE);
        COLORS.put("net.mcreator.terramity.block.HellspecAlloyBlockBlock", MapColor.COLOR_RED);
        COLORS.put("net.mcreator.terramity.block.HexingCircleBlock", MapColor.FIRE);
        COLORS.put("net.mcreator.terramity.block.IgneoRubyOreBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.IgneostoneBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.IgneostoneBrickSlabBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.IgneostoneBrickStairsBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.IgneostoneBrickWallBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.IgneostoneBricksBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.IgneostoneSlabBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.IgneostoneStairsBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.IgneostoneTileSlabBlock", MapColor.RAW_IRON);
        COLORS.put("net.mcreator.terramity.block.IgneostoneTileStairsBlock", MapColor.RAW_IRON);
        COLORS.put("net.mcreator.terramity.block.IgneostoneTilesBlock", MapColor.RAW_IRON);
        COLORS.put("net.mcreator.terramity.block.IgneostoneWallBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.IridescentShardBlockBlock", MapColor.ICE);
        COLORS.put("net.mcreator.terramity.block.IridiumBlockBlock", MapColor.TERRACOTTA_MAGENTA);
        COLORS.put("net.mcreator.terramity.block.MacroBlackHoleBombBlock", MapColor.COLOR_BLACK);
        COLORS.put("net.mcreator.terramity.block.MoondrillCannonBlock", MapColor.TERRACOTTA_PURPLE);
        COLORS.put("net.mcreator.terramity.block.MossyDungeonBlockBlock", MapColor.TERRACOTTA_LIGHT_GREEN);
        COLORS.put("net.mcreator.terramity.block.MossyDungeonBricksBlock", MapColor.STONE);
        COLORS.put("net.mcreator.terramity.block.NetherIridiumOreBlock", MapColor.COLOR_BROWN);
        COLORS.put("net.mcreator.terramity.block.NyxiumBlockBlock", MapColor.COLOR_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.NyxiumBrickSlabBlock", MapColor.ICE);
        COLORS.put("net.mcreator.terramity.block.NyxiumBrickStairsBlock", MapColor.ICE);
        COLORS.put("net.mcreator.terramity.block.NyxiumBrickWallBlock", MapColor.ICE);
        COLORS.put("net.mcreator.terramity.block.NyxiumBricksBlock", MapColor.ICE);
        COLORS.put("net.mcreator.terramity.block.NyxiumGlassBlock", MapColor.COLOR_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.NyxiumPanellingBlock", MapColor.COLOR_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.NyxiumPanellingSlabBlock", MapColor.COLOR_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.NyxiumPanellingStairsBlock", MapColor.COLOR_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.NyxiumPanellingWallBlock", MapColor.COLOR_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.NyxiumPlatingBlock", MapColor.COLOR_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.NyxiumPlatingSlabBlock", MapColor.COLOR_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.NyxiumPlatingStairsBlock", MapColor.COLOR_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.NyxiumTileSlabBlock", MapColor.CLAY);
        COLORS.put("net.mcreator.terramity.block.NyxiumTileStairsBlock", MapColor.CLAY);
        COLORS.put("net.mcreator.terramity.block.NyxiumTilesBlock", MapColor.CLAY);
        COLORS.put("net.mcreator.terramity.block.OfferingPedestalBlock", MapColor.TERRACOTTA_BROWN);
        COLORS.put("net.mcreator.terramity.block.OmenLampBlock", MapColor.PODZOL);
        COLORS.put("net.mcreator.terramity.block.OneWayStoneBlock", MapColor.COLOR_GRAY);
        COLORS.put("net.mcreator.terramity.block.OnyxBlockBlock", MapColor.COLOR_BLUE);
        COLORS.put("net.mcreator.terramity.block.PermeableOneWayStoneBlock", MapColor.COLOR_GRAY);
        COLORS.put("net.mcreator.terramity.block.PinkFairyJarBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.PolishedIgneostoneBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.PolishedIgneostoneButtonBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.PolishedIgneostonePressurePlateBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.PolishedIgneostoneSlabBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.PolishedIgneostoneStairsBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.PolishedIgneostoneWallBlock", MapColor.DIRT);
        COLORS.put("net.mcreator.terramity.block.ProfanedOreBlock", MapColor.TERRACOTTA_YELLOW);
        COLORS.put("net.mcreator.terramity.block.RawCosmiliteBlockBlock", MapColor.COLOR_PURPLE);
        COLORS.put("net.mcreator.terramity.block.RedWarpPipeBlock", MapColor.NETHER);
        COLORS.put("net.mcreator.terramity.block.ReveriumBlockBlock", MapColor.ICE);
        COLORS.put("net.mcreator.terramity.block.RubyBlockBlock", MapColor.CRIMSON_NYLIUM);
        COLORS.put("net.mcreator.terramity.block.RubyOreBlock", MapColor.CRIMSON_HYPHAE);
        COLORS.put("net.mcreator.terramity.block.SapphireBlockBlock", MapColor.COLOR_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.SapphireOreBlock", MapColor.TERRACOTTA_LIGHT_BLUE);
        COLORS.put("net.mcreator.terramity.block.ShadowflameBlock", MapColor.ICE);
        COLORS.put("net.mcreator.terramity.block.SlotMachineBlock", MapColor.TERRACOTTA_BROWN);
        COLORS.put("net.mcreator.terramity.block.SnowBricksBlock", MapColor.QUARTZ);
        COLORS.put("net.mcreator.terramity.block.SoulLampBlock", MapColor.WARPED_NYLIUM);
        COLORS.put("net.mcreator.terramity.block.SpikesBlock", MapColor.COLOR_GRAY);
        COLORS.put("net.mcreator.terramity.block.SpireKeyholeBlock", MapColor.STONE);
        COLORS.put("net.mcreator.terramity.block.StellarRemnantBlock", MapColor.COLOR_BLACK);
        COLORS.put("net.mcreator.terramity.block.StoneTileSlabBlock", MapColor.STONE);
        COLORS.put("net.mcreator.terramity.block.StoneTileStairsBlock", MapColor.STONE);
        COLORS.put("net.mcreator.terramity.block.StoneTilesBlock", MapColor.STONE);
        COLORS.put("net.mcreator.terramity.block.StygianBudBlock", MapColor.NETHER);
        COLORS.put("net.mcreator.terramity.block.TopazBlockBlock", MapColor.COLOR_ORANGE);
        COLORS.put("net.mcreator.terramity.block.TopazOreBlock", MapColor.TERRACOTTA_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.VentilationBlockBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.VirentiumAlloyBlockBlock", MapColor.COLOR_GREEN);
        COLORS.put("net.mcreator.terramity.block.VoidAlloyBlockBlock", MapColor.TERRACOTTA_GRAY);
        COLORS.put("net.mcreator.terramity.block.VoidAlloyBricksBlock", MapColor.TERRACOTTA_GRAY);
        COLORS.put("net.mcreator.terramity.block.VoidBaseBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.VoidBrickSlabBlock", MapColor.TERRACOTTA_GRAY);
        COLORS.put("net.mcreator.terramity.block.VoidBrickStairsBlock", MapColor.TERRACOTTA_GRAY);
        COLORS.put("net.mcreator.terramity.block.VoidBrickWallBlock", MapColor.TERRACOTTA_GRAY);
        COLORS.put("net.mcreator.terramity.block.VoidGlassBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.VoidPanellingBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.VoidPanellingSlabBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.VoidPanellingStairsBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.VoidPanellingWallBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.VoidTileSlabBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.VoidTileStairsBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.VoidTilesBlock", MapColor.TERRACOTTA_BLUE);
        COLORS.put("net.mcreator.terramity.block.WarpPipeBlock", MapColor.COLOR_GREEN);
        COLORS.put("net.mcreator.terramity.block.WarpTornadoBlock", MapColor.COLOR_LIGHT_GRAY);
        COLORS.put("net.mcreator.terramity.block.WhiteWarpPipeBlock", MapColor.CLAY);
        COLORS.put("net.mcreator.terramity.block.YellowWarpPipeBlock", MapColor.TERRACOTTA_YELLOW);
    }

    private TmMapColorTable() {
    }

    @Nullable
    public static MapColor lookup(String className) {
        return COLORS.get(className);
    }

    public static int size() {
        return COLORS.size();
    }
}
