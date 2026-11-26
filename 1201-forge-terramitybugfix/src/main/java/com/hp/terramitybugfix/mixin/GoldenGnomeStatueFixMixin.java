package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.block.GnomeStatueBlock;
import net.mcreator.terramity.block.GoldenGnomeStatueBlock;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.init.TerramityModEntities;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.GoldenGnomeStatueOnBlockRightClickedProcedure;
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
 * 修复金色地精雕像召唤 Gob Boss（GoldenGnomeStatueOnBlockRightClickedProcedure）：
 * 1. 服务端防连点锁、创造模式不消耗红帽；
 * 2. 替换雕像时保留原 FACING 朝向；
 * 3. 100 tick 后仅在原位置仍是普通 GNOME_STATUE 时才恢复金雕像，彻底堵死挖掉雕像刷金雕像与覆盖玩家箱子的漏洞；
 * 4. 使用原生多语言 Boss 标题发包替代 /title 命令。
 */
@Mixin(value = GoldenGnomeStatueOnBlockRightClickedProcedure.class, remap = false)
public abstract class GoldenGnomeStatueFixMixin {
    private static final ResourceLocation SOUND_POP = new ResourceLocation("terramity", "bottlepop");
    private static final ResourceLocation SOUND_HEXED = new ResourceLocation("terramity", "hexed");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeSummonGob(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        ItemStack mainHand = entity instanceof LivingEntity living ? living.getMainHandItem() : ItemStack.EMPTY;
        if (!mainHand.is(TerramityModItems.RED_GNOME_HAT_HELMET.get())) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        BlockState currentState = serverLevel.getBlockState(pos);
        if (!currentState.is(TerramityModBlocks.GOLDEN_GNOME_STATUE.get())) {
            return;
        }
        if (!TmWave2Helper.tryAcquireAltarLock(serverLevel, pos, 105)) {
            return;
        }

        if (!(entity instanceof Player player && player.getAbilities().instabuild)) {
            mainHand.shrink(1);
        }

        Direction facing = currentState.hasProperty(GoldenGnomeStatueBlock.FACING)
                ? currentState.getValue(GoldenGnomeStatueBlock.FACING)
                : Direction.NORTH;

        TmWave2Helper.sendBossTitle(
                serverLevel, x, y, z, 32.0,
                "title.terramitybugfix.boss.gob", "§6§l§oGob",
                "subtitle.terramitybugfix.boss.gob", "§7§lKing of Gnomes"
        );

        serverLevel.setBlock(pos, TerramityModBlocks.GNOME_STATUE.get().defaultBlockState().setValue(GnomeStatueBlock.FACING, facing), 3);
        serverLevel.sendParticles(ParticleTypes.SMOKE, x + 0.5, y, z + 0.5, 50, 0.0, 0.5, 0.0, 0.03);
        playSound(serverLevel, pos, SOUND_POP);

        TerramityMod.queueServerWork(100, () -> {
            if (!serverLevel.isLoaded(pos)) {
                return;
            }
            playSound(serverLevel, pos, SOUND_HEXED);
            serverLevel.sendParticles(ParticleTypes.LAVA, x, y + 10.0, z, 200, 0.0, 0.0, 0.0, 0.2);
            Entity gob = TerramityModEntities.GOB.get().spawn(serverLevel, BlockPos.containing(x, y + 10.0, z), MobSpawnType.MOB_SUMMONED);
            if (gob != null) {
                gob.setDeltaMovement(0.0, 0.0, 0.0);
            }
            // 仅当原位仍是召唤态普通地精雕像时才还原为金雕像，防止挖走雕像后刷出副本或覆盖他人方块
            if (serverLevel.getBlockState(pos).is(TerramityModBlocks.GNOME_STATUE.get())) {
                serverLevel.setBlock(pos, TerramityModBlocks.GOLDEN_GNOME_STATUE.get().defaultBlockState().setValue(GoldenGnomeStatueBlock.FACING, facing), 3);
            }
        });
    }

    private static void playSound(ServerLevel level, BlockPos pos, ResourceLocation id) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(id);
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }
}
