package com.hp.terramitybugfix.util;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.terramity.init.TerramityModItems;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeMod;

/**
 * 40 件 Terramity Curios 饰品的原生 AttributeModifier 映射表：
 * 完全替代原模组在 onEquip/onUnequip 中直接调用 setBaseValue 与登录时 CuriosBugFixProcedure 减属性的破坏性实现。
 */
public final class TmCurioAttrTable {
    private record AttrDef(Supplier<Attribute> attribute, String name, double amount, AttributeModifier.Operation op) {
    }

    private static volatile Map<Item, List<AttrDef>> table;

    private TmCurioAttrTable() {
    }

    private static Map<Item, List<AttrDef>> getTable() {
        Map<Item, List<AttrDef>> current = table;
        if (current != null) {
            return current;
        }
        synchronized (TmCurioAttrTable.class) {
            if (table == null) {
                Map<Item, List<AttrDef>> m = new HashMap<>(64);
                Supplier<Attribute> hp = () -> Attributes.MAX_HEALTH;
                Supplier<Attribute> armor = () -> Attributes.ARMOR;
                Supplier<Attribute> speed = () -> Attributes.MOVEMENT_SPEED;
                Supplier<Attribute> atkDmg = () -> Attributes.ATTACK_DAMAGE;
                Supplier<Attribute> atkSpd = () -> Attributes.ATTACK_SPEED;
                Supplier<Attribute> kbRes = () -> Attributes.KNOCKBACK_RESISTANCE;
                Supplier<Attribute> atkKb = () -> Attributes.ATTACK_KNOCKBACK;
                Supplier<Attribute> step = ForgeMod.STEP_HEIGHT_ADDITION;
                Supplier<Attribute> grav = ForgeMod.ENTITY_GRAVITY;
                Supplier<Attribute> blkReach = ForgeMod.BLOCK_REACH;
                Supplier<Attribute> entReach = ForgeMod.ENTITY_REACH;

                AttributeModifier.Operation add = AttributeModifier.Operation.ADDITION;
                AttributeModifier.Operation mulTotal = AttributeModifier.Operation.MULTIPLY_TOTAL;

                // 生命值饰品
                m.put(TerramityModItems.AMBROSIA.get(), List.of(new AttrDef(hp, "terramity_ambrosia_hp", 8.0, add)));
                m.put(TerramityModItems.CHAOS_HEART_RING.get(), List.of(new AttrDef(hp, "terramity_chaos_heart_hp", 8.0, add)));
                m.put(TerramityModItems.CELESTIAL_BREW.get(), List.of(new AttrDef(hp, "terramity_celestial_brew_hp", 4.0, add)));
                m.put(TerramityModItems.LIFE_RING_PLUS.get(), List.of(new AttrDef(hp, "terramity_life_ring_plus_hp", 4.0, add)));
                m.put(TerramityModItems.CHTHONIC_NECTAR.get(), List.of(new AttrDef(hp, "terramity_chthonic_nectar_hp", 20.0, add)));
                m.put(TerramityModItems.HOLY_HEART_NECKLACE.get(), List.of(new AttrDef(hp, "terramity_holy_heart_hp", 6.0, add)));
                m.put(TerramityModItems.HONEY_NECKLACE.get(), List.of(new AttrDef(hp, "terramity_honey_necklace_hp", 2.0, add)));
                m.put(TerramityModItems.LAVA_LOCKET.get(), List.of(new AttrDef(hp, "terramity_lava_locket_hp", 2.0, add)));
                m.put(TerramityModItems.LIFE_RING.get(), List.of(new AttrDef(hp, "terramity_life_ring_hp", 2.0, add)));
                m.put(TerramityModItems.NYXS_NECKLACE.get(), List.of(new AttrDef(hp, "terramity_nyxs_necklace_hp", 4.0, add)));
                m.put(TerramityModItems.PURITY_PENDANT.get(), List.of(new AttrDef(hp, "terramity_purity_pendant_hp", 4.0, add)));
                m.put(TerramityModItems.RADIANT_HONEY.get(), List.of(new AttrDef(hp, "terramity_radiant_honey_hp", 2.0, add)));
                m.put(TerramityModItems.SWAG_GLASSES.get(), List.of(new AttrDef(hp, "terramity_swag_glasses_hp", 2.0, add)));
                m.put(TerramityModItems.SOLAR_SAFEGUARD_PENDANT.get(), List.of(new AttrDef(hp, "terramity_solar_safeguard_hp", 4.0, add)));

                // 反重力与跨步高度饰品（重力采用 -75% 乘算，与 0.08 -> 0.02 完全等价且兼容其他重力模组）
                List<AttrDef> antiGrav = List.of(
                        new AttrDef(grav, "terramity_antigrav_gravity", -0.75, mulTotal),
                        new AttrDef(step, "terramity_antigrav_step", 0.4, add)
                );
                m.put(TerramityModItems.ANTI_GRAVITY_BELT.get(), antiGrav);
                m.put(TerramityModItems.ASTEROID_BELT.get(), antiGrav);
                m.put(TerramityModItems.KUIPER_BELT.get(), antiGrav);
                m.put(TerramityModItems.SPRING.get(), List.of(new AttrDef(step, "terramity_spring_step", 0.4, add)));
                m.put(TerramityModItems.EXPRESS_RING.get(), List.of(new AttrDef(step, "terramity_express_ring_step", 0.4, add)));
                m.put(TerramityModItems.GOLD_MEDAL.get(), List.of(
                        new AttrDef(hp, "terramity_gold_medal_hp", 4.0, add),
                        new AttrDef(step, "terramity_gold_medal_step", 0.6, add)
                ));

                // 护甲、攻速、移速、击退、触及距离饰品
                m.put(TerramityModItems.BALL_N_CHAIN.get(), List.of(
                        new AttrDef(kbRes, "terramity_ball_n_chain_kbres", 4.0, add),
                        new AttrDef(armor, "terramity_ball_n_chain_armor", 4.0, add),
                        new AttrDef(speed, "terramity_ball_n_chain_speed", -0.025, add)
                ));
                m.put(TerramityModItems.BUILDER_MITTS.get(), List.of(new AttrDef(blkReach, "terramity_builder_mitts_reach", 4.0, add)));
                m.put(TerramityModItems.GUARDIANS_HAND.get(), List.of(
                        new AttrDef(blkReach, "terramity_guardians_hand_blk_reach", 1.0, add),
                        new AttrDef(entReach, "terramity_guardians_hand_ent_reach", 1.0, add)
                ));
                m.put(TerramityModItems.CARDBOARD_NECKLACE.get(), List.of(new AttrDef(atkKb, "terramity_cardboard_kb", 1.0, add)));
                m.put(TerramityModItems.PISTON_CUFFS.get(), List.of(new AttrDef(atkKb, "terramity_piston_cuffs_kb", 1.0, add)));
                m.put(TerramityModItems.CARTON_OF_CHOCOLATE_MILK.get(), List.of(
                        new AttrDef(speed, "terramity_choco_milk_speed", 0.025, add),
                        new AttrDef(hp, "terramity_choco_milk_hp", -2.0, add)
                ));
                m.put(TerramityModItems.CARTON_OF_GLOWBERRY_MILK.get(), List.of(
                        new AttrDef(speed, "terramity_glow_milk_speed", 0.065, add),
                        new AttrDef(hp, "terramity_glow_milk_hp", -4.0, add)
                ));
                m.put(TerramityModItems.CARTON_OF_SWEETBERRY_MILK.get(), List.of(
                        new AttrDef(speed, "terramity_sweet_milk_speed", 0.05, add),
                        new AttrDef(hp, "terramity_sweet_milk_hp", -4.0, add)
                ));
                m.put(TerramityModItems.DIAMOND_GAUNTLET.get(), List.of(new AttrDef(armor, "terramity_diamond_gauntlet_armor", 2.0, add)));
                m.put(TerramityModItems.DIAMOND_EARRINGS.get(), List.of(new AttrDef(armor, "terramity_diamond_earrings_armor", 2.0, add)));
                m.put(TerramityModItems.DIAMOND_PENDANT.get(), List.of(new AttrDef(armor, "terramity_diamond_pendant_armor", 3.0, add)));
                m.put(TerramityModItems.DIAMOND_RING.get(), List.of(new AttrDef(armor, "terramity_diamond_ring_armor", 2.0, add)));
                m.put(TerramityModItems.DIAMOND_STUDDED_BELT.get(), List.of(new AttrDef(armor, "terramity_diamond_belt_armor", 4.0, add)));
                m.put(TerramityModItems.EYEGLASSES.get(), List.of(new AttrDef(armor, "terramity_eyeglasses_armor", 1.0, add)));
                m.put(TerramityModItems.LEATHER_BELT.get(), List.of(new AttrDef(armor, "terramity_leather_belt_armor", 2.0, add)));
                m.put(TerramityModItems.DR_BINTY.get(), List.of(new AttrDef(speed, "terramity_dr_binty_speed", 0.025, add)));
                m.put(TerramityModItems.ELECTRON_BRACELETS.get(), List.of(new AttrDef(atkSpd, "terramity_electron_atkspd", 0.5, add)));
                m.put(TerramityModItems.SACRED_SPEED_BRACELETS.get(), List.of(new AttrDef(atkSpd, "terramity_sacred_atkspd", 0.75, add)));
                m.put(TerramityModItems.NEUTRON_STAR.get(), List.of(new AttrDef(kbRes, "terramity_neutron_star_kbres", 10.0, add)));
                m.put(TerramityModItems.SWORDSMANS_SARASHI.get(), List.of(new AttrDef(atkDmg, "terramity_sarashi_atkdmg", 2.0, add)));

                table = m;
            }
            return table;
        }
    }

    public static Multimap<Attribute, AttributeModifier> buildModifiers(Item item, UUID slotUuid) {
        Multimap<Attribute, AttributeModifier> out = HashMultimap.create();
        List<AttrDef> defs = getTable().get(item);
        if (defs == null || defs.isEmpty()) {
            return out;
        }
        for (int i = 0; i < defs.size(); i++) {
            AttrDef def = defs.get(i);
            Attribute attr = def.attribute().get();
            if (attr == null) {
                continue;
            }
            UUID modUuid = (i == 0)
                    ? slotUuid
                    : new UUID(slotUuid.getMostSignificantBits(), slotUuid.getLeastSignificantBits() ^ (0x9E3779B97F4A7C15L * (i + 1)));
            out.put(attr, new AttributeModifier(modUuid, def.name(), def.amount(), def.op()));
        }
        return out;
    }
}
