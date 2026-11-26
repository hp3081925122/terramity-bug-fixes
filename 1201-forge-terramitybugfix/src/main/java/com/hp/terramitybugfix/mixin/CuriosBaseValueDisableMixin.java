package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 拦截全部 64 个 Terramity 饰品穿戴/卸下过程中的 AttributeInstance#setBaseValue 调用，
 * 同时保留弹簧饰品（Spring）等过程原有的药水效果逻辑，防止属性重复叠加或基础值被覆写损坏。
 */
@Mixin(value = {
        net.mcreator.terramity.procedures.AmbrosiaBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.AmbrosiaBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.AntiGravityBeltBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.AntiGravityBeltBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.BallNChainBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.BallNChainBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.BuilderMittsBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.BuilderMittsBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.CardboardNecklaceBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.CardboardNecklaceBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.CartonOfChocolateMilkBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.CartonOfChocolateMilkBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.CartonOfGlowberryMilkBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.CartonOfGlowberryMilkBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.CartonOfSweetberryMilkBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.CartonOfSweetberryMilkBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.CelestialBrewBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.CelestialBrewBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.ChthonicNectarBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.ChthonicNectarBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.DiamondGauntletBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.DiamondGauntletBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.DiamondPendantBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.DiamondPendantBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.DiamondRingBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.DiamondRingBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.DiamondStuddedBeltBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.DiamondStuddedBeltBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.DrBintyBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.DrBintyBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.ElectronBraceletsBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.ElectronBraceletsBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.EyeglassesBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.EyeglassesBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.GoldMedalBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.GoldMedalBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.GuardiansHandBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.GuardiansHandBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.HolyHeartNecklaceBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.HolyHeartNecklaceBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.HoneyNecklaceBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.HoneyNecklaceBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.LeatherBeltBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.LeatherBeltBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.NeutronStarBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.NeutronStarBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.NyxsNecklaceBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.NyxsNecklaceBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.PistonCuffsBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.PistonCuffsBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.PurityPendantBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.PurityPendantBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.RadiantHoneyBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.RadiantHoneyBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.SacredSpeedBraceletsBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.SacredSpeedBraceletsBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.SolarSafeguardPendantBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.SolarSafeguardPendantBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.SpringBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.SpringBaubleIsUnequippedProcedure.class,
        net.mcreator.terramity.procedures.StepHeightEquipProcedure.class,
        net.mcreator.terramity.procedures.StepHeightUnequipProcedure.class,
        net.mcreator.terramity.procedures.SwordsmansSarashiBaubleIsEquippedProcedure.class,
        net.mcreator.terramity.procedures.SwordsmansSarashiBaubleIsUnequippedProcedure.class
}, remap = false)
public abstract class CuriosBaseValueDisableMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;setBaseValue(D)V",
                    remap = true
            )
    )
    private static void terramitybugfix$skipCurioBaseValueMutation(AttributeInstance instance, double value) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCuriosAttributes)) {
            instance.setBaseValue(value);
        }
    }
}
