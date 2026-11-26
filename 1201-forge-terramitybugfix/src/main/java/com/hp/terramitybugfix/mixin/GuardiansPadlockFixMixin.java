package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmLocalizationHelper;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModEntities;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.GuardiansPadlockOnBlockRightClickedProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复试炼守卫挂锁（GuardiansPadlockOnBlockRightClickedProcedure）：
 * 增加防连点锁（防止 25 tick 内重复消耗尖塔钥匙并刷出多只 Boss）、创造模式免消耗与原生多语言标题。
 */
@Mixin(value = GuardiansPadlockOnBlockRightClickedProcedure.class, remap = false)
public abstract class GuardiansPadlockFixMixin {
    private static final ResourceLocation SOUND_UNLOCK = new ResourceLocation("terramity", "unlock");
    private static final ResourceLocation SOUND_HEXED = new ResourceLocation("terramity", "hexed");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeSummonGuardian(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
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
                player.displayClientMessage(TmLocalizationHelper.localizeChat("§cRequires spire key to summon guardian!"), true);
            }
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!TmWave2Helper.tryAcquireAltarLock(serverLevel, pos, 60)) {
            return;
        }

        if (!(entity instanceof Player player && player.getAbilities().instabuild)) {
            if (hasMain) {
                mainHand.shrink(1);
            } else {
                offHand.shrink(1);
            }
        }

        playSound(serverLevel, pos, SOUND_UNLOCK, 1.5F, 0.9F);
        TmWave2Helper.sendBossTitle(
                serverLevel, x, y, z, 32.0,
                "title.terramitybugfix.boss.trial_guardian", "§3§l§oTrial Guardian",
                "subtitle.terramitybugfix.boss.trial_guardian", "§7§lBulwark of the spire"
        );

        TerramityMod.queueServerWork(25, () -> {
            if (!serverLevel.isLoaded(pos)) {
                return;
            }
            BlockPos spawnPos = BlockPos.containing(x, y + 10.0, z);
            Entity guardian = TerramityModEntities.TRIAL_GUARDIAN.get().spawn(serverLevel, spawnPos, MobSpawnType.MOB_SUMMONED);
            if (guardian != null) {
                guardian.setDeltaMovement(0.0, 0.0, 0.0);
            }
            playSound(serverLevel, spawnPos, SOUND_HEXED, 3.0F, 0.9F);
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, x, y + 10.0, z, 60, 0.5, 0.0, 0.5, 0.2);
        });
    }

    private static void playSound(ServerLevel level, BlockPos pos, ResourceLocation id, float vol, float pitch) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(id);
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.NEUTRAL, vol, pitch);
        }
    }
}
