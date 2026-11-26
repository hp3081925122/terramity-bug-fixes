package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.GobSlamEffectProcedure;
import net.mcreator.terramity.procedures.GundalfSlamProcedure;
import net.mcreator.terramity.procedures.SuperSnifferSlamEffectProcedure;
import net.mcreator.terramity.procedures.SuperSnifferStompEffectProcedure;
import net.mcreator.terramity.procedures.UltraSnifferSlamEffectProcedure;
import net.mcreator.terramity.procedures.UltraSnifferStompEffectProcedure;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 清理 6 个 Boss 砸地/践踏过程中遗留的空字符串命令派发（performPrefixedCommand(..., "")），避免无意义的 Brigadier 命令解析开销与日志噪音。
 */
@Mixin(value = {
        GobSlamEffectProcedure.class,
        SuperSnifferSlamEffectProcedure.class,
        UltraSnifferSlamEffectProcedure.class,
        SuperSnifferStompEffectProcedure.class,
        UltraSnifferStompEffectProcedure.class,
        GundalfSlamProcedure.class
}, remap = false)
public abstract class BossSlamEmptyCommandFixMixin {
    @Redirect(
            method = "*",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/commands/Commands;performPrefixedCommand(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)I",
                    remap = true
            )
    )
    private static int terramitybugfix$skipEmptyCommand(Commands commands, CommandSourceStack source, String command) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)
                && (command == null || command.isBlank())) {
            return 0;
        }
        return commands.performPrefixedCommand(source, command);
    }
}
