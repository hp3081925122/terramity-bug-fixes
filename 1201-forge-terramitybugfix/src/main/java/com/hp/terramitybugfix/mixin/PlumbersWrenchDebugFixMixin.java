package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.procedures.PlumbersWrenchRightclickedOnBlockProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 PlumbersWrenchRightclickedOnBlockProcedure：
 * 将右键老虎机泄漏的 (Debug) 内部概率信息限定为仅创造模式或管理员（权限等级 >= 2）可见，并支持本地化。
 */
@Mixin(value = PlumbersWrenchRightclickedOnBlockProcedure.class, remap = false)
public abstract class PlumbersWrenchDebugFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$gateSlotMachineDebug(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        if (world == null || entity == null) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!world.getBlockState(pos).is(TerramityModBlocks.SLOT_MACHINE.get())) {
            return;
        }
        ci.cancel();
        if (entity instanceof Player player && !player.level().isClientSide() && (player.isCreative() || player.hasPermissions(2))) {
            BlockEntity be = world.getBlockEntity(pos);
            double chances = be != null ? be.getPersistentData().getDouble("chances") : -1.0;
            long rolls = Math.round(be != null ? be.getPersistentData().getDouble("rolls") : -1.0);
            Component msg = TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixLocalization)
                    ? Component.translatable("message.terramitybugfix.slot_machine_debug", chances, rolls)
                    : Component.literal("(Debug) Chances = " + chances + ", Rolls = " + rolls);
            player.displayClientMessage(msg, true);
        }
    }
}
