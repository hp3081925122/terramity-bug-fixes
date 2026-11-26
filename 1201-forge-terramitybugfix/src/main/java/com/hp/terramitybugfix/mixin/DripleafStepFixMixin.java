package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.DripleafStepActiveTickConditionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复垂滴叶步（DripleafStepActiveTickConditionProcedure）：
 * 1. 修复全套翠绿盔甲判定误写 && 为 ||（原版脱三件仍不失效）；
 * 2. 改用延迟队列移除自身效果防止 tickEffects 迭代 CME；
 * 3. 记录并还原被临时覆盖的水/岩浆原状态，并登记为临时方块杜绝无限刷大型垂滴叶与破坏水源。
 */
@Mixin(value = DripleafStepActiveTickConditionProcedure.class, remap = false)
public abstract class DripleafStepFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeDripleafStep(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity living) || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        boolean fullSet = living.getItemBySlot(EquipmentSlot.HEAD).is(TerramityModItems.VIRENTIUM_ARMOR_HELMET.get())
                && living.getItemBySlot(EquipmentSlot.CHEST).is(TerramityModItems.VIRENTIUM_ARMOR_CHESTPLATE.get())
                && living.getItemBySlot(EquipmentSlot.LEGS).is(TerramityModItems.VIRENTIUM_ARMOR_LEGGINGS.get())
                && living.getItemBySlot(EquipmentSlot.FEET).is(TerramityModItems.VIRENTIUM_ARMOR_BOOTS.get());
        if (!fullSet) {
            TmEffectFixHelper.deferRemoveEffect(living, TerramityModMobEffects.DRIPLEAF_STEP.get());
            return;
        }
        if (living.isSpectator()) {
            return;
        }

        BlockPos pos = BlockPos.containing(x, y - 0.5, z);
        if (!serverLevel.isLoaded(pos)) {
            return;
        }
        BlockState existing = serverLevel.getBlockState(pos);
        Block block = existing.getBlock();
        if (block == Blocks.WATER || block == Blocks.LAVA || block == Blocks.AIR) {
            BlockState restore = existing;
            serverLevel.setBlock(pos, Blocks.BIG_DRIPLEAF.defaultBlockState(), 3);
            TmWave2Helper.markTemporaryBlock(serverLevel, pos, 20, restore);
            TerramityMod.queueServerWork(20, () -> {
                if (serverLevel.isLoaded(pos)
                        && TmWave2Helper.isTemporaryBlock(serverLevel, pos)
                        && serverLevel.getBlockState(pos).is(Blocks.BIG_DRIPLEAF)) {
                    serverLevel.setBlock(pos, TmWave2Helper.consumeRestoreState(serverLevel, pos), 3);
                }
            });
        }
    }
}
