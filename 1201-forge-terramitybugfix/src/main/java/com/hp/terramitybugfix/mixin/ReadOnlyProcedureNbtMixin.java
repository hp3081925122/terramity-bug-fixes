package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 30 个纯只读过程（含每帧运行的弹药 HUD 显示过程）调用 ItemStack#getOrCreateTag() 向物品写入空 {} 标签的 NBT 污染问题。
 */
@Mixin(value = {
        net.mcreator.terramity.procedures.AmmoDisplayStringProcedure.class,
        net.mcreator.terramity.procedures.BellsOverlay2Procedure.class,
        net.mcreator.terramity.procedures.BellsOverlay3Procedure.class,
        net.mcreator.terramity.procedures.BellsOverlayProcedure.class,
        net.mcreator.terramity.procedures.BigAmmoConditionProcedure.class,
        net.mcreator.terramity.procedures.BloodContractButtonConditionProcedure.class,
        net.mcreator.terramity.procedures.BloodContractNameProcedure.class,
        net.mcreator.terramity.procedures.BloodContractSignedConditionProcedure.class,
        net.mcreator.terramity.procedures.BombOverlay1Procedure.class,
        net.mcreator.terramity.procedures.BombOverlay2Procedure.class,
        net.mcreator.terramity.procedures.BombOverlay3Procedure.class,
        net.mcreator.terramity.procedures.CancelOcarinaSoundsProcedure.class,
        net.mcreator.terramity.procedures.CherriesOverlay1Procedure.class,
        net.mcreator.terramity.procedures.CherriesOverlay2Procedure.class,
        net.mcreator.terramity.procedures.CherriesOverlay3Procedure.class,
        net.mcreator.terramity.procedures.MusicSheetBuffsProcedure.class,
        net.mcreator.terramity.procedures.OcarinaOfPowerPlayerFinishesUsingItemProcedure.class,
        net.mcreator.terramity.procedures.OcarinaOfPowerRightclickedProcedure.class,
        net.mcreator.terramity.procedures.OcarinaSlotBuffsProcedure.class,
        net.mcreator.terramity.procedures.OffhandAmmoDisplayStringProcedure.class,
        net.mcreator.terramity.procedures.OffhandBigAmmoConProcedure.class,
        net.mcreator.terramity.procedures.SlotsSevenOverlay2Procedure.class,
        net.mcreator.terramity.procedures.SlotsSevenOverlay3Procedure.class,
        net.mcreator.terramity.procedures.SlotsSevenOverlayProcedure.class,
        net.mcreator.terramity.procedures.SongID1CheckProcedure.class,
        net.mcreator.terramity.procedures.SongID2CheckProcedure.class,
        net.mcreator.terramity.procedures.SongID3CheckProcedure.class,
        net.mcreator.terramity.procedures.SongID4CheckProcedure.class,
        net.mcreator.terramity.procedures.SongID5CheckProcedure.class
}, remap = false)
public abstract class ReadOnlyProcedureNbtMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;getOrCreateTag()Lnet/minecraft/nbt/CompoundTag;",
                    remap = true
            )
    )
    private static CompoundTag terramitybugfix$readOnlyTag(ItemStack stack) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixReadOnlyNbtPollution)) {
            return TmBugfixHelpers.getTagReadOnly(stack);
        }
        return stack.getOrCreateTag();
    }
}
