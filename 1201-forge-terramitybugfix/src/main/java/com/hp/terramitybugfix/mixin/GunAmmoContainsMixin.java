package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 43 个枪械与弹药过程使用 Inventory#contains(new ItemStack(...)) 进行严格 NBT 匹配的问题，
 * 改为按物品类型匹配，解决 Create: Destroy、More Potion Effects 等模组为弹药附加空 NBT 后无法装弹的缺陷。
 */
@Mixin(value = {
        net.mcreator.terramity.procedures.AdvancedAutomaticRifleRightclickedProcedure.class,
        net.mcreator.terramity.procedures.AdvancedBurstRifleRightclickedProcedure.class,
        net.mcreator.terramity.procedures.AdvancedPistolRightclickedProcedure.class,
        net.mcreator.terramity.procedures.AntiMaterialRifleRightclickedProcedure.class,
        net.mcreator.terramity.procedures.AntimatterRifleRightclickedProcedure.class,
        net.mcreator.terramity.procedures.AsphodelRightclickedProcedure.class,
        net.mcreator.terramity.procedures.BasicPistolRightclickedProcedure.class,
        net.mcreator.terramity.procedures.BasicRifleRightclickedProcedure.class,
        net.mcreator.terramity.procedures.BigIronRightclickedProcedure.class,
        net.mcreator.terramity.procedures.BlasphemicRaptureRightclickedProcedure.class,
        net.mcreator.terramity.procedures.BlunderbussRightclickedProcedure.class,
        net.mcreator.terramity.procedures.CelestialSixtyRightclickedProcedure.class,
        net.mcreator.terramity.procedures.ConductiteLaserRifleRightclickedProcedure.class,
        net.mcreator.terramity.procedures.CosmicStormRightclickedProcedure.class,
        net.mcreator.terramity.procedures.DavyJonesRightclickedProcedure.class,
        net.mcreator.terramity.procedures.DivineInterventionRightclickedProcedure.class,
        net.mcreator.terramity.procedures.EliteRifleRightclickedProcedure.class,
        net.mcreator.terramity.procedures.FireCannonProcedure.class,
        net.mcreator.terramity.procedures.FiveThousandMagnumRightclickedProcedure.class,
        net.mcreator.terramity.procedures.FlareGunRightclickedProcedure.class,
        net.mcreator.terramity.procedures.FlintlockPistolRightclickedProcedure.class,
        net.mcreator.terramity.procedures.FortunesFavorRightclickedProcedure.class,
        net.mcreator.terramity.procedures.GaiasTempestRightclickedProcedure.class,
        net.mcreator.terramity.procedures.HellfireFlurryRightclickedProcedure.class,
        net.mcreator.terramity.procedures.HellfireReloadMathProcedure.class,
        net.mcreator.terramity.procedures.MeteorGunRightclickedProcedure.class,
        net.mcreator.terramity.procedures.NihilityRightclickedProcedure.class,
        net.mcreator.terramity.procedures.OlympusReloadMathProcedure.class,
        net.mcreator.terramity.procedures.OlympusRightclickedProcedure.class,
        net.mcreator.terramity.procedures.OnyxStormRightclickedProcedure.class,
        net.mcreator.terramity.procedures.PlaguePistolRightclickedProcedure.class,
        net.mcreator.terramity.procedures.PlaguebringerRightclickedProcedure.class,
        net.mcreator.terramity.procedures.PumpActionReloadMathProcedure.class,
        net.mcreator.terramity.procedures.PumpActionShotgunRightclickedProcedure.class,
        net.mcreator.terramity.procedures.RequiemRightclickedProcedure.class,
        net.mcreator.terramity.procedures.RocketLauncherRightclickedProcedure.class,
        net.mcreator.terramity.procedures.SawedOffShotgunRightclickedProcedure.class,
        net.mcreator.terramity.procedures.SixShooterRightclickedProcedure.class,
        net.mcreator.terramity.procedures.StairwayToHeavenRightclickedProcedure.class,
        net.mcreator.terramity.procedures.SuppressedAdvancedPistolRightclickedProcedure.class,
        net.mcreator.terramity.procedures.TitanomachyRightclickedProcedure.class,
        net.mcreator.terramity.procedures.VulcanRightclickedProcedure.class
}, remap = false)
public abstract class GunAmmoContainsMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Inventory;contains(Lnet/minecraft/world/item/ItemStack;)Z",
                    remap = true
            )
    )
    private static boolean terramitybugfix$matchAmmoByItemType(Inventory inventory, ItemStack stack) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixGunAmmoNbtMatching)) {
            return TmBugfixHelpers.inventoryHasItemType(inventory, stack);
        }
        return inventory.contains(stack);
    }
}
