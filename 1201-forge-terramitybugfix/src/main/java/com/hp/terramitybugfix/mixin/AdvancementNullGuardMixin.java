package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.procedures.EmbeddedSwordOnBlockRightClickedProcedure;
import net.mcreator.terramity.procedures.SlotMachineCherriesProcedure;
import net.mcreator.terramity.procedures.SlotMachineLemonsProcedure;
import net.mcreator.terramity.procedures.SlotMachineLoseAnimationProcedure;
import net.mcreator.terramity.procedures.SlotMachineRightClickProcedure;
import net.mcreator.terramity.procedures.SlotMachineWinAnimationProcedure;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.PlayerAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 为 Terramity 全部 6 个调用 PlayerAdvancements#getOrStartProgress 的过程补充空进度安全兜底：
 * 防止整合包通过数据包禁用或裁剪对应进度后，点击老虎机或拔石中剑时抛出 NullPointerException 崩服。
 */
@Mixin(value = {
        EmbeddedSwordOnBlockRightClickedProcedure.class,
        SlotMachineCherriesProcedure.class,
        SlotMachineLemonsProcedure.class,
        SlotMachineLoseAnimationProcedure.class,
        SlotMachineRightClickProcedure.class,
        SlotMachineWinAnimationProcedure.class
}, remap = false)
public abstract class AdvancementNullGuardMixin {
    @Redirect(
            method = "*",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/PlayerAdvancements;getOrStartProgress(Lnet/minecraft/advancements/Advancement;)Lnet/minecraft/advancements/AdvancementProgress;",
                    remap = true
            )
    )
    private static AdvancementProgress terramitybugfix$safeGetOrStartProgress(PlayerAdvancements advancements, Advancement advancement) {
        if (advancement == null && TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return TmWave3Helper.getDummyDoneProgress();
        }
        return advancements.getOrStartProgress(advancement);
    }
}
