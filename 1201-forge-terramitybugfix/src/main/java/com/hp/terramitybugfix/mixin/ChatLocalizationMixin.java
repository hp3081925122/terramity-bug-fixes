package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmLocalizationHelper;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 将 54 个过程中硬编码英文玩家聊天与动作栏提示的 Component.literal(...) 转为可翻译键组件。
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
        net.mcreator.terramity.procedures.BlackWarpPipeProcProcedure.class,
        net.mcreator.terramity.procedures.BluePipeProcProcedure.class,
        net.mcreator.terramity.procedures.CelestialSixtyRightclickedProcedure.class,
        net.mcreator.terramity.procedures.ConductiteLaserRifleRightclickedProcedure.class,
        net.mcreator.terramity.procedures.CosmicStormRightclickedProcedure.class,
        net.mcreator.terramity.procedures.DavyJonesRightclickedProcedure.class,
        net.mcreator.terramity.procedures.DivineFlightOnEffectActiveTickProcedure.class,
        net.mcreator.terramity.procedures.DivineInterventionRightclickedProcedure.class,
        net.mcreator.terramity.procedures.EliteRifleRightclickedProcedure.class,
        net.mcreator.terramity.procedures.EmbeddedSwordOnBlockRightClickedProcedure.class,
        net.mcreator.terramity.procedures.FiveThousandMagnumRightclickedProcedure.class,
        net.mcreator.terramity.procedures.FlareGunRightclickedProcedure.class,
        net.mcreator.terramity.procedures.FlintlockPistolRightclickedProcedure.class,
        net.mcreator.terramity.procedures.FlippedGravityOnEffectActiveTickProcedure.class,
        net.mcreator.terramity.procedures.FortunesFavorRightclickedProcedure.class,
        net.mcreator.terramity.procedures.GaiasTempestRightclickedProcedure.class,
        net.mcreator.terramity.procedures.GreenPipeProcProcedure.class,
        net.mcreator.terramity.procedures.GuardiansPadlockOnBlockRightClickedProcedure.class,
        net.mcreator.terramity.procedures.HellfireFlurryRightclickedProcedure.class,
        net.mcreator.terramity.procedures.MeteorGunRightclickedProcedure.class,
        net.mcreator.terramity.procedures.NihilityRightclickedProcedure.class,
        net.mcreator.terramity.procedures.NoAmmoInInventoryProcedure.class,
        net.mcreator.terramity.procedures.OcarinaOfPowerRightclickedProcedure.class,
        net.mcreator.terramity.procedures.OlympusRightclickedProcedure.class,
        net.mcreator.terramity.procedures.OnyxStormRightclickedProcedure.class,
        net.mcreator.terramity.procedures.OutOfAmmoProcedure.class,
        net.mcreator.terramity.procedures.PlaguePistolRightclickedProcedure.class,
        net.mcreator.terramity.procedures.PlaguebringerRightclickedProcedure.class,
        net.mcreator.terramity.procedures.PlumbersWrenchRightclickedOnBlockProcedure.class,
        net.mcreator.terramity.procedures.PumpActionShotgunRightclickedProcedure.class,
        net.mcreator.terramity.procedures.RedPipeProcProcedure.class,
        net.mcreator.terramity.procedures.RequiemRightclickedProcedure.class,
        net.mcreator.terramity.procedures.SawedOffShotgunRightclickedProcedure.class,
        net.mcreator.terramity.procedures.SixShooterRightclickedProcedure.class,
        net.mcreator.terramity.procedures.SlotMachineRightClickProcedure.class,
        net.mcreator.terramity.procedures.SpireKeyholeOnBlockRightClickedProcedure.class,
        net.mcreator.terramity.procedures.StairwayToHeavenRightclickedProcedure.class,
        net.mcreator.terramity.procedures.SuppressedAdvancedPistolRightclickedProcedure.class,
        net.mcreator.terramity.procedures.TitanomachyRightclickedProcedure.class,
        net.mcreator.terramity.procedures.TomeOfCommotionItemInHandTickProcedure.class,
        net.mcreator.terramity.procedures.TwoHandedGunProcProcedure.class,
        net.mcreator.terramity.procedures.VulcanRightclickedProcedure.class,
        net.mcreator.terramity.procedures.WarpWhistleStartProcedure.class,
        net.mcreator.terramity.procedures.WhiteWarpPipeProcProcedure.class,
        net.mcreator.terramity.procedures.YellowPipeProcProcedure.class
}, remap = false)
public abstract class ChatLocalizationMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
                    remap = true
            )
    )
    private static MutableComponent terramitybugfix$localizeChatLiteral(String text) {
        return TmLocalizationHelper.localizeChat(text);
    }
}
