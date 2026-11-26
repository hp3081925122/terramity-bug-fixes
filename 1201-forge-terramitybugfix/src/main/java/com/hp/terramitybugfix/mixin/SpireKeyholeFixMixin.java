package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmLocalizationHelper;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.KeyholeBreakProcedure;
import net.mcreator.terramity.procedures.SpireKeyholeOnBlockRightClickedProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复尖塔钥匙孔（SpireKeyholeOnBlockRightClickedProcedure）：增加防连点锁防止 15 tick 解锁延迟期间连续吞掉多把钥匙，并支持创造模式免消耗。
 */
@Mixin(value = SpireKeyholeOnBlockRightClickedProcedure.class, remap = false)
public abstract class SpireKeyholeFixMixin {
    private static final ResourceLocation SOUND_UNLOCK = new ResourceLocation("terramity", "unlock");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeUnlockKeyhole(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        ItemStack mainHand = entity instanceof LivingEntity living ? living.getMainHandItem() : ItemStack.EMPTY;
        ItemStack offHand = entity instanceof LivingEntity living ? living.getOffhandItem() : ItemStack.EMPTY;
        boolean hasMain = mainHand.is(TerramityModItems.SPIRE_KEY.get());
        boolean hasOff = offHand.is(TerramityModItems.SPIRE_KEY.get());
        if (!hasMain && !hasOff) {
            if (entity instanceof Player player) {
                player.displayClientMessage(TmLocalizationHelper.localizeChat("§cRequires spire key to unlock!"), true);
            }
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!TmWave2Helper.tryAcquireAltarLock(serverLevel, pos, 30)) {
            return;
        }
        if (!(entity instanceof Player player && player.getAbilities().instabuild)) {
            if (hasMain) {
                mainHand.shrink(1);
            } else {
                offHand.shrink(1);
            }
        }
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_UNLOCK);
        if (sound != null) {
            serverLevel.playSound(null, pos, sound, SoundSource.NEUTRAL, 1.5F, 1.0F);
        }
        TerramityMod.queueServerWork(15, () -> {
            if (serverLevel.isLoaded(pos)) {
                KeyholeBreakProcedure.execute(serverLevel, x, y, z);
            }
        });
    }
}
