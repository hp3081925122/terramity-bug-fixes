package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.block.OfferingPedestalBlock;
import net.mcreator.terramity.init.TerramityModEntities;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.OfferingPedestalOnBlockRightClickedProcedure;
import net.mcreator.terramity.procedures.WizardsSafeSpawnProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复祭品基座召唤双子巫师（OfferingPedestalOnBlockRightClickedProcedure）：
 * 1. 增加防连点锁、服务端校验与创造模式免消耗；
 * 2. 按大教堂长轴朝向正确偏移 ±19 格（修复结构旋转至东西向时仍沿 Z 轴偏移导致巫师卡墙窒息的问题）；
 * 3. 使用原生多语言 Boss Title 发包替代 /title 命令。
 */
@Mixin(value = OfferingPedestalOnBlockRightClickedProcedure.class, remap = false)
public abstract class OfferingPedestalFixMixin {
    private static final ResourceLocation SOUND_CANDLE = new ResourceLocation("minecraft", "block.candle.extinguish");
    private static final ResourceLocation SOUND_HEXED = new ResourceLocation("terramity", "hexed");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeSummonWizards(LevelAccessor world, double x, double y, double z, BlockState blockstate, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        ItemStack mainHand = entity instanceof LivingEntity living ? living.getMainHandItem() : ItemStack.EMPTY;
        if (!mainHand.is(TerramityModItems.OCCULT_FABRIC.get())) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!TmWave2Helper.tryAcquireAltarLock(serverLevel, pos, 60)) {
            return;
        }
        if (!(entity instanceof Player player && player.getAbilities().instabuild)) {
            mainHand.shrink(1);
        }

        serverLevel.sendParticles(ParticleTypes.SMOKE, x + 0.5, y, z + 0.5, 50, 0.0, 0.5, 0.0, 0.03);
        playSound(serverLevel, pos, SOUND_CANDLE);

        TmWave2Helper.sendBossTitle(
                serverLevel, x, y, z, 32.0,
                "title.terramitybugfix.boss.shadow_wizards", "§4§l§oShadow Wizards",
                "subtitle.terramitybugfix.boss.shadow_wizards", "§7§lUnease brews within..."
        );

        Direction facing = blockstate != null && blockstate.hasProperty(OfferingPedestalBlock.FACING)
                ? blockstate.getValue(OfferingPedestalBlock.FACING)
                : Direction.NORTH;
        // 大教堂结构中祭坛朝向沿长轴：NORTH/SOUTH 时双巫师在 Z±19，结构旋转 90 度为 EAST/WEST 时沿 X±19
        final double merlinX = facing.getAxis() == Direction.Axis.X ? x - facing.getStepX() * 19.0 : x;
        final double merlinZ = facing.getAxis() == Direction.Axis.Z ? z - facing.getStepZ() * 19.0 : z;
        final double circeX = facing.getAxis() == Direction.Axis.X ? x + facing.getStepX() * 19.0 : x;
        final double circeZ = facing.getAxis() == Direction.Axis.Z ? z + facing.getStepZ() * 19.0 : z;

        TerramityMod.queueServerWork(35, () -> {
            if (!serverLevel.isLoaded(pos)) {
                return;
            }
            playSound(serverLevel, pos, SOUND_HEXED);

            serverLevel.sendParticles(TerramityModParticleTypes.STYGIAN_PARTICLE.get(), merlinX, y + 2.0, merlinZ, 100, 0.0, 0.0, 0.0, 0.2);
            Entity merlin = TerramityModEntities.ENCHANTER_MERLIN.get().spawn(serverLevel, BlockPos.containing(merlinX, y + 2.0, merlinZ), MobSpawnType.MOB_SUMMONED);
            if (merlin != null) {
                merlin.setDeltaMovement(0.0, 0.0, 0.0);
            }
            WizardsSafeSpawnProcedure.execute(serverLevel, merlinX, y + 2.0, merlinZ);

            serverLevel.sendParticles(TerramityModParticleTypes.STYGIAN_PARTICLE.get(), circeX, y + 2.0, circeZ, 100, 0.0, 0.0, 0.0, 0.2);
            Entity circe = TerramityModEntities.SORCERESS_CIRCE.get().spawn(serverLevel, BlockPos.containing(circeX, y + 2.0, circeZ), MobSpawnType.MOB_SUMMONED);
            if (circe != null) {
                circe.setDeltaMovement(0.0, 0.0, 0.0);
            }
            WizardsSafeSpawnProcedure.execute(serverLevel, circeX, y + 2.0, circeZ);
        });
    }

    private static void playSound(ServerLevel level, BlockPos pos, ResourceLocation id) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(id);
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }
}
