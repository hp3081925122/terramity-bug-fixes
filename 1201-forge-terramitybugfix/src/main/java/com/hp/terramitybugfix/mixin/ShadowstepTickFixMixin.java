package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.ShadowstepOnEffectActiveTickProcedure;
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
 * 修复暗影步（ShadowstepOnEffectActiveTickProcedure）：
 * 1. 脱下外质术士盔甲时通过延迟队列移除自身效果，避免在 tickEffects 迭代中触发 CME；
 * 2. 放置暗影步临时方块前记录原流体状态，消失时还原水/岩浆源方块而非永久抹除流体。
 */
@Mixin(value = ShadowstepOnEffectActiveTickProcedure.class, remap = false)
public abstract class ShadowstepTickFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeShadowstepTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity living) || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        boolean fullSet = living.getItemBySlot(EquipmentSlot.HEAD).is(TerramityModItems.EXODIUM_WARLOCK_HELMET.get())
                && living.getItemBySlot(EquipmentSlot.CHEST).is(TerramityModItems.EXODIUM_WARLOCK_CHESTPLATE.get())
                && living.getItemBySlot(EquipmentSlot.LEGS).is(TerramityModItems.EXODIUM_WARLOCK_LEGGINGS.get())
                && living.getItemBySlot(EquipmentSlot.FEET).is(TerramityModItems.EXODIUM_WARLOCK_BOOTS.get());
        if (!fullSet) {
            TmEffectFixHelper.deferRemoveEffect(living, TerramityModMobEffects.SHADOWSTEP.get());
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
            if (!existing.isAir()) {
                TmWave2Helper.markTemporaryBlock(serverLevel, pos, 40, existing);
            }
            serverLevel.setBlock(pos, TerramityModBlocks.SHADOWSTEP_BLOCK.get().defaultBlockState(), 3);
        }
    }
}
