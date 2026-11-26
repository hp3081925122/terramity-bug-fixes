package com.hp.terramitybugfix.mixin;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmCurioAttrTable;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * 为 40 件属性类 Terramity 饰品原生实现 ICurioItem#getAttributeModifiers，
 * 使用 Curios 瞬态修饰符替代直接改写玩家基础属性值，彻底解决跨服/重登/死亡导致的永久掉血与跨步高度损坏。
 */
@Mixin(value = {
        net.mcreator.terramity.item.AmbrosiaItem.class,
        net.mcreator.terramity.item.AntiGravityBeltItem.class,
        net.mcreator.terramity.item.AsteroidBeltItem.class,
        net.mcreator.terramity.item.BallNChainItem.class,
        net.mcreator.terramity.item.BuilderMittsItem.class,
        net.mcreator.terramity.item.CardboardNecklaceItem.class,
        net.mcreator.terramity.item.CartonOfChocolateMilkItem.class,
        net.mcreator.terramity.item.CartonOfGlowberryMilkItem.class,
        net.mcreator.terramity.item.CartonOfSweetberryMilkItem.class,
        net.mcreator.terramity.item.CelestialBrewItem.class,
        net.mcreator.terramity.item.ChaosHeartRingItem.class,
        net.mcreator.terramity.item.ChthonicNectarItem.class,
        net.mcreator.terramity.item.DiamondEarringsItem.class,
        net.mcreator.terramity.item.DiamondGauntletItem.class,
        net.mcreator.terramity.item.DiamondPendantItem.class,
        net.mcreator.terramity.item.DiamondRingItem.class,
        net.mcreator.terramity.item.DiamondStuddedBeltItem.class,
        net.mcreator.terramity.item.DrBintyItem.class,
        net.mcreator.terramity.item.ElectronBraceletsItem.class,
        net.mcreator.terramity.item.ExpressRingItem.class,
        net.mcreator.terramity.item.EyeglassesItem.class,
        net.mcreator.terramity.item.GoldMedalItem.class,
        net.mcreator.terramity.item.GuardiansHandItem.class,
        net.mcreator.terramity.item.HolyHeartNecklaceItem.class,
        net.mcreator.terramity.item.HoneyNecklaceItem.class,
        net.mcreator.terramity.item.KuiperBeltItem.class,
        net.mcreator.terramity.item.LavaLocketItem.class,
        net.mcreator.terramity.item.LeatherBeltItem.class,
        net.mcreator.terramity.item.LifeRingItem.class,
        net.mcreator.terramity.item.LifeRingPlusItem.class,
        net.mcreator.terramity.item.NeutronStarItem.class,
        net.mcreator.terramity.item.NyxsNecklaceItem.class,
        net.mcreator.terramity.item.PistonCuffsItem.class,
        net.mcreator.terramity.item.PurityPendantItem.class,
        net.mcreator.terramity.item.RadiantHoneyItem.class,
        net.mcreator.terramity.item.SacredSpeedBraceletsItem.class,
        net.mcreator.terramity.item.SolarSafeguardPendantItem.class,
        net.mcreator.terramity.item.SpringItem.class,
        net.mcreator.terramity.item.SwagGlassesItem.class,
        net.mcreator.terramity.item.SwordsmansSarashiItem.class
}, remap = false)
public abstract class CuriosAttributeModifiersMixin extends Item implements ICurioItem {
    protected CuriosAttributeModifiersMixin(Properties properties) {
        super(properties);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid, ItemStack stack) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCuriosAttributes)) {
            return HashMultimap.create();
        }
        return TmCurioAttrTable.buildModifiers(this, uuid);
    }
}
