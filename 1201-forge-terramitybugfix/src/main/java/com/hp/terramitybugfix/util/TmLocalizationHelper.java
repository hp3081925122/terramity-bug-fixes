package com.hp.terramitybugfix.util;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * 硬编码文本本地化映射中心：涵盖 168 条物品/方块 Tooltip、31 条聊天提示与 18 个方块实体容器名。
 */
public final class TmLocalizationHelper {
    private static final Map<String, String> TOOLTIP_MAP = new HashMap<>(256);
    private static final Map<String, String> CHAT_MAP = new HashMap<>(64);
    private static final Map<String, String> BE_NAME_MAP = new HashMap<>(32);

    static {
        TOOLTIP_MAP.put("§7Ammo: Gold Rounds", "tooltip.terramitybugfix.line_1");
        TOOLTIP_MAP.put("§6Active Ability:", "tooltip.terramitybugfix.line_2");
        TOOLTIP_MAP.put("§e -Inflicts §fGlowing §eon all entities in a 100 block distance", "tooltip.terramitybugfix.line_3");
        TOOLTIP_MAP.put("§3 -120 second cooldown", "tooltip.terramitybugfix.line_4");
        TOOLTIP_MAP.put("§6Passive Effect:", "tooltip.terramitybugfix.line_5");
        TOOLTIP_MAP.put("§9 +8 Max Health", "tooltip.terramitybugfix.line_6");
        TOOLTIP_MAP.put("§e -Grants §cLife Steal", "tooltip.terramitybugfix.line_7");
        TOOLTIP_MAP.put("§e -You burn with §dShadowflame §ein sunlight", "tooltip.terramitybugfix.line_8");
        TOOLTIP_MAP.put("§9 -Reduced gravity", "tooltip.terramitybugfix.line_9");
        TOOLTIP_MAP.put("§9 +Increased step height", "tooltip.terramitybugfix.line_10");
        TOOLTIP_MAP.put("§7Ammo: Echo Rounds", "tooltip.terramitybugfix.line_11");
        TOOLTIP_MAP.put("§7Ammo: Antimatter Rounds", "tooltip.terramitybugfix.line_12");
        TOOLTIP_MAP.put("§e -Provides a 20% chance to randomly teleport away when taking damage, but inflicts §4Hexed", "tooltip.terramitybugfix.line_13");
        TOOLTIP_MAP.put("§e -Grants §fDivine Flight §efor 3 seconds", "tooltip.terramitybugfix.line_14");
        TOOLTIP_MAP.put("§3 -10 second cooldown", "tooltip.terramitybugfix.line_15");
        TOOLTIP_MAP.put("§7Ammo: Hellspec Shells", "tooltip.terramitybugfix.line_16");
        TOOLTIP_MAP.put("§e -Grants the ability to slam, propelling you downward and stopping fall damage", "tooltip.terramitybugfix.line_17");
        TOOLTIP_MAP.put("§7(Default Keybind: C)", "tooltip.terramitybugfix.line_18");
        TOOLTIP_MAP.put("§dAn axe once wielded by a god of destruction", "tooltip.terramitybugfix.line_19");
        TOOLTIP_MAP.put("§6On Right Click:", "tooltip.terramitybugfix.line_20");
        TOOLTIP_MAP.put("§e -Create a massive damaging shockwave to nearby foes that inflicts them with §fVulnerability", "tooltip.terramitybugfix.line_21");
        TOOLTIP_MAP.put("§e -Significantly lowers movement speed", "tooltip.terramitybugfix.line_22");
        TOOLTIP_MAP.put("§9 +4 Armor", "tooltip.terramitybugfix.line_23");
        TOOLTIP_MAP.put("§9 +4 Knockback resistance", "tooltip.terramitybugfix.line_24");
        TOOLTIP_MAP.put("§7Ammo: Copper Rounds", "tooltip.terramitybugfix.line_25");
        TOOLTIP_MAP.put("§6Dash Ability:", "tooltip.terramitybugfix.line_26");
        TOOLTIP_MAP.put("§e -Provides a powerful dash that bounces you into the air", "tooltip.terramitybugfix.line_27");
        TOOLTIP_MAP.put("§7(Default Keybind: V)", "tooltip.terramitybugfix.line_28");
        TOOLTIP_MAP.put("§e -Immunity to explosions", "tooltip.terramitybugfix.line_29");
        TOOLTIP_MAP.put("§e -Provides a short range random teleport", "tooltip.terramitybugfix.line_30");
        TOOLTIP_MAP.put("Blood Contract", "tooltip.terramitybugfix.line_31");
        TOOLTIP_MAP.put("BloodContractUI", "tooltip.terramitybugfix.line_31");
        TOOLTIP_MAP.put("Ammo Bag", "container.terramitybugfix.ammo_bag");
        TOOLTIP_MAP.put("Cardboard Box", "container.terramitybugfix.cardboard_box");
        TOOLTIP_MAP.put("Cardboard Box Marked", "container.terramitybugfix.cardboard_box_marked");
        TOOLTIP_MAP.put("§7Ammo: Iron Nuggets", "tooltip.terramitybugfix.line_32");
        TOOLTIP_MAP.put("§e -Explode upon taking damage, damaging enemies around you", "tooltip.terramitybugfix.line_33");
        TOOLTIP_MAP.put("§7 (Does not damage surroundings)", "tooltip.terramitybugfix.line_34");
        TOOLTIP_MAP.put("§9 +4 Increased block reach", "tooltip.terramitybugfix.line_35");
        TOOLTIP_MAP.put("§9 +Increased knockback", "tooltip.terramitybugfix.line_36");
        TOOLTIP_MAP.put("§e -Immunity to §2Hunger §eand §7Weakness", "tooltip.terramitybugfix.line_37");
        TOOLTIP_MAP.put("§9 +Moderately increased movement speed", "tooltip.terramitybugfix.line_38");
        TOOLTIP_MAP.put("§9 -2 Max Health", "tooltip.terramitybugfix.line_39");
        TOOLTIP_MAP.put("§e -Immunity to §2Hunger§e, §7Weakness§e, and §fGlowing", "tooltip.terramitybugfix.line_40");
        TOOLTIP_MAP.put("§9 +Massively increased movement speed", "tooltip.terramitybugfix.line_41");
        TOOLTIP_MAP.put("§9 -4 Max Health", "tooltip.terramitybugfix.line_42");
        TOOLTIP_MAP.put("§9 +Largely increased movement speed", "tooltip.terramitybugfix.line_43");
        TOOLTIP_MAP.put("§9 +4 Max Health", "tooltip.terramitybugfix.line_44");
        TOOLTIP_MAP.put("§e -Teleport to the location of the enemy you last hit, within a 30 second timespan where it's possible", "tooltip.terramitybugfix.line_45");
        TOOLTIP_MAP.put("§3 -66 second cooldown", "tooltip.terramitybugfix.line_46");
        TOOLTIP_MAP.put("§cThe power of the chthonic void", "tooltip.terramitybugfix.line_47");
        TOOLTIP_MAP.put("§e -Your entire inventory except for your curios baubles will be cleared upon death, even if you revive", "tooltip.terramitybugfix.line_48");
        TOOLTIP_MAP.put("§e -You become incapable of reviving via fairy bottle", "tooltip.terramitybugfix.line_49");
        TOOLTIP_MAP.put("§9 +20 Max Health", "tooltip.terramitybugfix.line_50");
        TOOLTIP_MAP.put("§7(Gamerule KeepInventory will not change the effect)", "tooltip.terramitybugfix.line_51");
        TOOLTIP_MAP.put("§e -Grants §fInvisibility", "tooltip.terramitybugfix.line_52");
        TOOLTIP_MAP.put("§7Ammo: Batteries", "tooltip.terramitybugfix.line_53");
        TOOLTIP_MAP.put("§e -Displays health of the entity you're looking at", "tooltip.terramitybugfix.line_54");
        TOOLTIP_MAP.put("§7(Overlay configurable in config)", "tooltip.terramitybugfix.line_55");
        TOOLTIP_MAP.put("§6Armor Set Ability:", "tooltip.terramitybugfix.line_56");
        TOOLTIP_MAP.put("§e -Factory Reset: Clear ALL status effects", "tooltip.terramitybugfix.line_57");
        TOOLTIP_MAP.put("§3 -180 second cooldown", "tooltip.terramitybugfix.line_58");
        TOOLTIP_MAP.put("§7Ammo: Daemonium Shells", "tooltip.terramitybugfix.line_59");
        TOOLTIP_MAP.put("§9A weapon favored by servants of the void", "tooltip.terramitybugfix.line_60");
        TOOLTIP_MAP.put("§6On Swing:", "tooltip.terramitybugfix.line_61");
        TOOLTIP_MAP.put("§e -Release a wave of darkness that goes through walls", "tooltip.terramitybugfix.line_62");
        TOOLTIP_MAP.put("§e -Grants permanent §bDivergency", "tooltip.terramitybugfix.line_63");
        TOOLTIP_MAP.put("§9 -35% Damage dealt", "tooltip.terramitybugfix.line_64");
        TOOLTIP_MAP.put("§aIt's not cheating if it's a feature!", "tooltip.terramitybugfix.line_65");
        TOOLTIP_MAP.put("§e -Toggle the ability to automatically lock on to the closest entity within a 7 meter distance", "tooltip.terramitybugfix.line_66");
        TOOLTIP_MAP.put("§9 +2 Armor", "tooltip.terramitybugfix.line_67");
        TOOLTIP_MAP.put("§9 +3 Armor", "tooltip.terramitybugfix.line_68");
        TOOLTIP_MAP.put("§e -Grants §bDivergency §efor 15 seconds", "tooltip.terramitybugfix.line_69");
        TOOLTIP_MAP.put("§3 -60 second cooldown", "tooltip.terramitybugfix.line_70");
        TOOLTIP_MAP.put("§7Ammo: Iridium Rounds", "tooltip.terramitybugfix.line_71");
        TOOLTIP_MAP.put("§9 +Increased attack speed", "tooltip.terramitybugfix.line_72");
        TOOLTIP_MAP.put("§9A legendary weapon for a legendary fighter", "tooltip.terramitybugfix.line_73");
        TOOLTIP_MAP.put("§9 +25% Damage reduction", "tooltip.terramitybugfix.line_74");
        TOOLTIP_MAP.put("§9 +0.8x Damage dealt", "tooltip.terramitybugfix.line_75");
        TOOLTIP_MAP.put("§9 +1.2x Damage dealt", "tooltip.terramitybugfix.line_76");
        TOOLTIP_MAP.put("§4 Does not stack with itself", "tooltip.terramitybugfix.line_77");
        TOOLTIP_MAP.put("§e -Drops an extra experience orb on kill", "tooltip.terramitybugfix.line_78");
        TOOLTIP_MAP.put("§e -The experience orb is worth 2x the original XP reward", "tooltip.terramitybugfix.line_79");
        TOOLTIP_MAP.put("§e -Grants §bSpeed I", "tooltip.terramitybugfix.line_80");
        TOOLTIP_MAP.put("§e -Grants §2Jump Boost II", "tooltip.terramitybugfix.line_81");
        TOOLTIP_MAP.put("§e -Grants §fHaste I", "tooltip.terramitybugfix.line_82");
        TOOLTIP_MAP.put("§e -Immunity to §8Blindness and §8Darkness", "tooltip.terramitybugfix.line_83");
        TOOLTIP_MAP.put("§9 +1 Armor", "tooltip.terramitybugfix.line_84");
        TOOLTIP_MAP.put("§9A pirate's trusty eyepatch", "tooltip.terramitybugfix.line_85");
        TOOLTIP_MAP.put("§e -Lose vision in your left eye", "tooltip.terramitybugfix.line_86");
        TOOLTIP_MAP.put("§9 +1.33x Damage dealt", "tooltip.terramitybugfix.line_87");
        TOOLTIP_MAP.put("§9 +Increased damage dealt equal to 1/4 of your saturation", "tooltip.terramitybugfix.line_88");
        TOOLTIP_MAP.put("§e -Provides a moderate dash", "tooltip.terramitybugfix.line_89");
        TOOLTIP_MAP.put("§e -Release a large burst of fire that sets you and whats around you on fire", "tooltip.terramitybugfix.line_90");
        TOOLTIP_MAP.put("§e -Anything caught in the burst of fire takes immense damage", "tooltip.terramitybugfix.line_91");
        TOOLTIP_MAP.put("§e -Immunity to fire", "tooltip.terramitybugfix.line_92");
        TOOLTIP_MAP.put("§7[Can be one-handed]", "tooltip.terramitybugfix.line_93");
        TOOLTIP_MAP.put("§7[Can be shot one-handed]", "tooltip.terramitybugfix.line_94");
        TOOLTIP_MAP.put("§e -Grants infinite §fDivine Flight §ebut you will die in one hit", "tooltip.terramitybugfix.line_95");
        TOOLTIP_MAP.put("§e -All damage dealt afflicts enemies with §7Wither §efor 20 seconds", "tooltip.terramitybugfix.line_96");
        TOOLTIP_MAP.put("§e -Deal 2x damage §7(lasts for 5 seconds)", "tooltip.terramitybugfix.line_97");
        TOOLTIP_MAP.put("§3 -35 second cooldown", "tooltip.terramitybugfix.line_98");
        TOOLTIP_MAP.put("§eCongratulations! Congratulations! Congratulations! Congratulations...", "tooltip.terramitybugfix.line_99");
        TOOLTIP_MAP.put("§9 +10% Damage dealt", "tooltip.terramitybugfix.line_100");
        TOOLTIP_MAP.put("§9 +10% Damage reduction", "tooltip.terramitybugfix.line_101");
        TOOLTIP_MAP.put("§e -15% chance to inflict §fLevitation §eon attack", "tooltip.terramitybugfix.line_102");
        TOOLTIP_MAP.put("§7Casts a Trial Guardian's Hand that fires a laser and spins", "tooltip.terramitybugfix.line_103");
        TOOLTIP_MAP.put("§7The laser can hurt the user as well, so use with care", "tooltip.terramitybugfix.line_104");
        TOOLTIP_MAP.put("§9 +1 Increased reach", "tooltip.terramitybugfix.line_105");
        TOOLTIP_MAP.put("§e -Empower your next swing to release a wave of armor-piercing magic", "tooltip.terramitybugfix.line_106");
        TOOLTIP_MAP.put("§7Ammo: Throwing Bombs", "tooltip.terramitybugfix.line_107");
        TOOLTIP_MAP.put("§e -Grants §bAmped §efor 10 seconds", "tooltip.terramitybugfix.line_108");
        TOOLTIP_MAP.put("§9A powerful sword once wielded by a legendary hero", "tooltip.terramitybugfix.line_109");
        TOOLTIP_MAP.put("§e -When at full health, release a wave of magic energy that pierces even bedrock", "tooltip.terramitybugfix.line_110");
        TOOLTIP_MAP.put("§e -Grants §fImmunity", "tooltip.terramitybugfix.line_111");
        TOOLTIP_MAP.put("§9 +6 Max Health", "tooltip.terramitybugfix.line_112");
        TOOLTIP_MAP.put("You shouldn't have this!", "tooltip.terramitybugfix.line_113");
        TOOLTIP_MAP.put("§9 +2 Max Health", "tooltip.terramitybugfix.line_114");
        TOOLTIP_MAP.put("§e -Grants §fDivine Flight §efor 10 seconds", "tooltip.terramitybugfix.line_115");
        TOOLTIP_MAP.put("§e -Smited if in presence of the sky when the effect ends", "tooltip.terramitybugfix.line_116");
        TOOLTIP_MAP.put("§e -Provides an immensely powerful dash", "tooltip.terramitybugfix.line_117");
        TOOLTIP_MAP.put("§9Shockingly durable", "tooltip.terramitybugfix.line_118");
        TOOLTIP_MAP.put("§e -Fire an ice cube that slows any foe it hits", "tooltip.terramitybugfix.line_119");
        TOOLTIP_MAP.put("§e -Provides a weak backdash", "tooltip.terramitybugfix.line_120");
        TOOLTIP_MAP.put("§9 -Massively reduced gravity", "tooltip.terramitybugfix.line_121");
        TOOLTIP_MAP.put("§e -Provides powerful dash", "tooltip.terramitybugfix.line_122");
        TOOLTIP_MAP.put("§9 +33% Damage dealt to enemies on fire", "tooltip.terramitybugfix.line_123");
        TOOLTIP_MAP.put("§e -Grants §dRegeneration I §ewhile on fire", "tooltip.terramitybugfix.line_124");
        TOOLTIP_MAP.put("§e -Reduces cooldowns by 25% upon killing an enemy", "tooltip.terramitybugfix.line_125");
        TOOLTIP_MAP.put("§7Ammo: Virentium Rockets", "tooltip.terramitybugfix.line_126");
        TOOLTIP_MAP.put("§e -Grants infinite knockback resistance", "tooltip.terramitybugfix.line_127");
        TOOLTIP_MAP.put("§e -Grants §dM§8i§ds§8p§dr§8o§dg§8r§da§8m§dm§8e§dd§e for 8 seconds", "tooltip.terramitybugfix.line_128");
        TOOLTIP_MAP.put("§aA pearl necklace that turns energy back into food", "tooltip.terramitybugfix.line_129");
        TOOLTIP_MAP.put("§e -Converts experience levels into hunger, automatically feeding you with sufficient EXP", "tooltip.terramitybugfix.line_130");
        TOOLTIP_MAP.put("§e -Grants §dRegeneration I §eduring the night", "tooltip.terramitybugfix.line_131");
        TOOLTIP_MAP.put("§e -Play a tune that when fully played, can apply certain effects", "tooltip.terramitybugfix.line_132");
        TOOLTIP_MAP.put("Ocarina of Power", "tooltip.terramitybugfix.line_133");
        TOOLTIP_MAP.put("§9Wield the vacuum of an empty void", "tooltip.terramitybugfix.line_134");
        TOOLTIP_MAP.put("§6On Hit:", "tooltip.terramitybugfix.line_135");
        TOOLTIP_MAP.put("§e -Does reverse knockback", "tooltip.terramitybugfix.line_136");
        TOOLTIP_MAP.put("§7Ammo: None", "tooltip.terramitybugfix.line_137");
        TOOLTIP_MAP.put("§7Decays bedrock, allowing it to be mined", "tooltip.terramitybugfix.line_138");
        TOOLTIP_MAP.put("§e -Immunity to poison", "tooltip.terramitybugfix.line_139");
        TOOLTIP_MAP.put("§e -Gain the ability to §9Chip Crit §eon any form of damage", "tooltip.terramitybugfix.line_140");
        TOOLTIP_MAP.put("§e -§9Chip Crits §edo 1.66x damage, with a base chance of 15%, increasing 5% with each level of §aLuck", "tooltip.terramitybugfix.line_141");
        TOOLTIP_MAP.put("§e -Grants §cStrength II §efor 5 seconds", "tooltip.terramitybugfix.line_142");
        TOOLTIP_MAP.put("§e -Heal a full heart everytime you deal damage", "tooltip.terramitybugfix.line_143");
        TOOLTIP_MAP.put("§3 -5 second cooldown", "tooltip.terramitybugfix.line_144");
        TOOLTIP_MAP.put("§e -Provides a moderate dash that heals half a heart", "tooltip.terramitybugfix.line_145");
        TOOLTIP_MAP.put("§e -Grants §bSpeed III §efor 3 seconds upon taking damage", "tooltip.terramitybugfix.line_146");
        TOOLTIP_MAP.put("§e -Provides a moderate range teleport in the direction you are looking", "tooltip.terramitybugfix.line_147");
        TOOLTIP_MAP.put("§e -Take 2 hearts of damage on use", "tooltip.terramitybugfix.line_148");
        TOOLTIP_MAP.put("§e -Grants §9Water Breathing", "tooltip.terramitybugfix.line_149");
        TOOLTIP_MAP.put("§e -Grants §fDolphin's Grace§e, §9Water Breathing§e, and §aNight Vision §ewhen in water", "tooltip.terramitybugfix.line_150");
        TOOLTIP_MAP.put("§e -Provides a 15% chance to void damage and grant §fInvisibility §eand §bSpeed IV §efor 2 seconds", "tooltip.terramitybugfix.line_151");
        TOOLTIP_MAP.put("§9Blazingly Fast", "tooltip.terramitybugfix.line_152");
        TOOLTIP_MAP.put("§e -Fire a small cinder that lights foes ablaze", "tooltip.terramitybugfix.line_153");
        TOOLTIP_MAP.put("§e -Heal half a heart each second while on fire", "tooltip.terramitybugfix.line_154");
        TOOLTIP_MAP.put("§e -Completely protects you from the dangers of the End's void", "tooltip.terramitybugfix.line_155");
        TOOLTIP_MAP.put("§e -Heal half a heart each second while standing still", "tooltip.terramitybugfix.line_156");
        TOOLTIP_MAP.put("§e -Inflicts §7Slowness II", "tooltip.terramitybugfix.line_157");
        TOOLTIP_MAP.put("§9 +50% damage dealt when standing still", "tooltip.terramitybugfix.line_158");
        TOOLTIP_MAP.put("§9Get your head in the clouds", "tooltip.terramitybugfix.line_159");
        TOOLTIP_MAP.put("§e -Inflicts §fSlow Falling §eon foes", "tooltip.terramitybugfix.line_160");
        TOOLTIP_MAP.put("§e -Teleport behind any entity you look at, no matter the distance", "tooltip.terramitybugfix.line_161");
        TOOLTIP_MAP.put("§9 +2 melee damage", "tooltip.terramitybugfix.line_162");
        TOOLTIP_MAP.put("§e -15% chance to strike lightning on attack, increasing 5% with each level of §aLuck", "tooltip.terramitybugfix.line_163");
        TOOLTIP_MAP.put("§6When Thrown:", "tooltip.terramitybugfix.line_164");
        TOOLTIP_MAP.put("§e -Throw into the overworld sky to pierce the heavens and awaken its wrath", "tooltip.terramitybugfix.line_165");
        TOOLTIP_MAP.put("§e -Marks targets you look at within a 64 meter distance with §fGlowing", "tooltip.terramitybugfix.line_166");
        TOOLTIP_MAP.put("§7A look into an endless mass of souls damned for eternity", "tooltip.terramitybugfix.line_167");
        TOOLTIP_MAP.put("§7(Block)", "tooltip.terramitybugfix.line_168");

        CHAT_MAP.put("Full magazine!", "message.terramitybugfix.full_magazine");
        CHAT_MAP.put("Already loaded!", "message.terramitybugfix.already_loaded");
        CHAT_MAP.put("Out of ammo!", "message.terramitybugfix.out_of_ammo");
        CHAT_MAP.put("No ammo!", "message.terramitybugfix.no_ammo");
        CHAT_MAP.put("Reloading...", "message.terramitybugfix.reloading");
        CHAT_MAP.put("Black warp pipes must be bound to a white warp pipe", "message.terramitybugfix.black_pipe_need_white");
        CHAT_MAP.put("Pipes too far apart", "message.terramitybugfix.pipes_too_far");
        CHAT_MAP.put("Full charge!", "message.terramitybugfix.full_charge");
        CHAT_MAP.put("No battery in inventory!", "message.terramitybugfix.no_battery");
        CHAT_MAP.put("You cannot fly that high!", "message.terramitybugfix.cannot_fly_high");
        CHAT_MAP.put("Right click with an empty hand to pull the sword", "message.terramitybugfix.pull_sword_empty_hand");
        CHAT_MAP.put("Loaded gun!", "message.terramitybugfix.loaded_gun");
        CHAT_MAP.put("Can't reload one-handed!", "message.terramitybugfix.cant_reload_one_handed");
        CHAT_MAP.put("§cRequires spire key to summon guardian!", "message.terramitybugfix.requires_spire_key_guardian");
        CHAT_MAP.put("No ammo in inventory!", "message.terramitybugfix.no_ammo_inventory");
        CHAT_MAP.put("Select a song before playing! (Sneak + Right Click)", "message.terramitybugfix.select_song_first");
        CHAT_MAP.put("Out of ammo! (Sneak + Right Click to Reload)", "message.terramitybugfix.out_of_ammo_reload_hint");
        CHAT_MAP.put("Wrench unbound", "message.terramitybugfix.wrench_unbound");
        CHAT_MAP.put("Slot machine already rolling!", "message.terramitybugfix.slot_machine_rolling");
        CHAT_MAP.put("Put item in off-hand to use slot machine!", "message.terramitybugfix.slot_machine_offhand");
        CHAT_MAP.put("§cRequires spire key to unlock!", "message.terramitybugfix.requires_spire_key_unlock");
        CHAT_MAP.put("Creeper Hiss", "message.terramitybugfix.sound_creeper_hiss");
        CHAT_MAP.put("Creeper Hurt", "message.terramitybugfix.sound_creeper_hurt");
        CHAT_MAP.put("Bell", "message.terramitybugfix.sound_bell");
        CHAT_MAP.put("Broken Glass", "message.terramitybugfix.sound_broken_glass");
        CHAT_MAP.put("Door", "message.terramitybugfix.sound_door");
        CHAT_MAP.put("Discord Ping", "message.terramitybugfix.sound_discord_ping");
        CHAT_MAP.put("Can not hold in off hand!", "message.terramitybugfix.cannot_hold_offhand");
        CHAT_MAP.put("Must be played in presence of the sky", "message.terramitybugfix.must_play_under_sky");
        CHAT_MAP.put("Not a valid location!", "message.terramitybugfix.not_valid_location");
        CHAT_MAP.put("White warp pipes cannot be entered", "message.terramitybugfix.white_pipe_no_enter");

        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.BlackWarpPipeBlockEntity", "container.terramitybugfix.black_warp_pipe");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.BlueFairyJarBlockEntity", "container.terramitybugfix.blue_fairy_jar");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.BlueWarpPipeBlockEntity", "container.terramitybugfix.blue_warp_pipe");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.CardboardBoxBlockEntity", "container.terramitybugfix.cardboard_box");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.CardboardBoxMarkedBlockEntity", "container.terramitybugfix.cardboard_box_marked");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.CthonianVoidBlockEntity", "container.terramitybugfix.chthonian_void");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.GreenFairyJarBlockEntity", "container.terramitybugfix.green_fairy_jar");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.HexingCircleTileEntity", "container.terramitybugfix.hexing_circle");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.MoondrillCannonBlockEntity", "container.terramitybugfix.moondrill_cannon");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.MoonstoneLampBlockEntity", "container.terramitybugfix.moonstone_lamp");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.PinkFairyJarBlockEntity", "container.terramitybugfix.pink_fairy_jar");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.RedWarpPipeBlockEntity", "container.terramitybugfix.red_warp_pipe");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.ShadowstepBlockBlockEntity", "container.terramitybugfix.shadowstep_block");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.SlotMachineTileEntity", "container.terramitybugfix.slot_machine");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.WarpPipeBlockEntity", "container.terramitybugfix.warp_pipe");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.WarpTornadoTileEntity", "container.terramitybugfix.warp_tornado");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.WhiteWarpPipeBlockEntity", "container.terramitybugfix.white_warp_pipe");
        BE_NAME_MAP.put("net.mcreator.terramity.block.entity.YellowWarpPipeBlockEntity", "container.terramitybugfix.yellow_warp_pipe");
    }

    private TmLocalizationHelper() {
    }

    public static MutableComponent localizeTooltip(String literal) {
        if (literal != null && TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixLocalization)) {
            String key = TOOLTIP_MAP.get(literal);
            if (key != null) {
                return Component.translatable(key);
            }
        }
        return Component.literal(literal == null ? "" : literal);
    }

    public static MutableComponent localizeChat(String literal) {
        if (literal != null && TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixLocalization)) {
            String key = CHAT_MAP.get(literal);
            if (key != null) {
                return Component.translatable(key);
            }
        }
        return Component.literal(literal == null ? "" : literal);
    }

    public static Component localizeBlockEntityName(String className, Component fallback) {
        if (className != null && TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixLocalization)) {
            String key = BE_NAME_MAP.get(className);
            if (key != null) {
                return Component.translatable(key);
            }
        }
        return fallback;
    }
}
