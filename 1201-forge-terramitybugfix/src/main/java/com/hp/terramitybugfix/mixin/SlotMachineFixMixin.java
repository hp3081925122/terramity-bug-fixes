package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmLocalizationHelper;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.SlotMachineCherriesProcedure;
import net.mcreator.terramity.procedures.SlotMachineLemonsProcedure;
import net.mcreator.terramity.procedures.SlotMachineLoseAnimationProcedure;
import net.mcreator.terramity.procedures.SlotMachineRightClickProcedure;
import net.mcreator.terramity.procedures.SlotMachineWinAnimationProcedure;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 彻底重写老虎机右键逻辑（保留原版概率、动画、音效与龙蛋成就），修复全部 6 项高危问题：
 * 1. 完整保存 ItemStack NBT（修复吞附魔/潜影盒内容与 1 耐久无限翻新漏洞）；
 * 2. 停服或卸载导致 rolling=true 永久锁死时自动超时解锁；
 * 3. 用原生合并 ItemEntity 生成替代最多 256 次 /summon 命令执行；
 * 4. 派奖与重置前校验方块实体仍在且会话令牌匹配（修复中途破坏触发 totalNum=-1 异常与幽灵物品）；
 * 5. 创造模式不错误扣除玩家副手筹码；
 * 6. 仅在服务端执行并复用统一多语言提示。
 */
@Mixin(value = SlotMachineRightClickProcedure.class, remap = false)
public abstract class SlotMachineFixMixin {
    private static final String TAG_ROLL_START = "tm_roll_start";
    private static final String TAG_ROLL_TOKEN = "tm_roll_token";
    private static final String TAG_BET_STACK = "tm_bet_stack";
    private static final ResourceLocation ADV_DUMBEST = new ResourceLocation("terramity", "dumbest_person_alive_advancement");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeSlotMachine(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        BlockPos pos = BlockPos.containing(x, y, z);
        BlockEntity be = serverLevel.getBlockEntity(pos);
        if (be == null) {
            return;
        }

        ItemStack offhand = entity instanceof LivingEntity living ? living.getOffhandItem() : ItemStack.EMPTY;
        if (offhand.isEmpty()) {
            if (entity instanceof Player player) {
                player.displayClientMessage(TmLocalizationHelper.localizeChat("Put item in off-hand to use slot machine!"), true);
            }
            return;
        }

        CompoundTag data = be.getPersistentData();
        long now = serverLevel.getGameTime();
        if (data.getBoolean("rolling")) {
            long startTick = data.getLong(TAG_ROLL_START);
            // 若旧存档或重启/卸载导致 rolling=true 卡死超过 240 tick，自动解锁
            if (startTick > 0L && now - startTick < 240L) {
                if (entity instanceof Player player) {
                    player.displayClientMessage(TmLocalizationHelper.localizeChat("Slot machine already rolling!"), true);
                }
                return;
            }
            data.putBoolean("rolling", false);
        }

        // 确保 chances 与 rolls 处于合理正值（兼容未被正确初始化的老虎机）
        double rolls = data.getDouble("rolls");
        double chances = data.getDouble("chances");
        if (rolls <= 0.0) {
            rolls = Mth.nextInt(serverLevel.random, 2, 4);
            data.putDouble("rolls", rolls);
        }
        if (chances <= 0.0) {
            double maxChance = rolls == 2.0 ? 0.6 : (rolls == 3.0 ? 0.5 : 0.4);
            chances = Mth.nextDouble(serverLevel.random, 0.1, maxChance);
            data.putDouble("chances", chances);
        }

        int betCount = offhand.getCount();
        ItemStack betTemplate = offhand.copy();
        betTemplate.setCount(1);
        long token = serverLevel.random.nextLong();
        if (token == 0L) {
            token = 1L;
        }

        data.putBoolean("rolling", true);
        data.putLong(TAG_ROLL_START, now);
        data.putLong(TAG_ROLL_TOKEN, token);
        data.putDouble("totalNum", betCount);
        ResourceLocation itemKey = ForgeRegistries.ITEMS.getKey(betTemplate.getItem());
        if (itemKey != null) {
            data.putString("item", itemKey.toString());
        }
        data.put(TAG_BET_STACK, betTemplate.save(new CompoundTag()));
        be.setChanged();
        BlockState state = serverLevel.getBlockState(pos);
        serverLevel.sendBlockUpdated(pos, state, state, 3);

        // 龙蛋成就检查
        if (betTemplate.is(Blocks.DRAGON_EGG.asItem()) && entity instanceof ServerPlayer serverPlayer) {
            Advancement adv = serverPlayer.server.getAdvancements().getAdvancement(ADV_DUMBEST);
            if (adv != null) {
                AdvancementProgress progress = serverPlayer.getAdvancements().getOrStartProgress(adv);
                if (!progress.isDone()) {
                    for (String criteria : progress.getRemainingCriteria()) {
                        serverPlayer.getAdvancements().award(adv, criteria);
                    }
                }
            }
        }

        // 生存模式扣除副手筹码
        if (!(entity instanceof Player player && player.getAbilities().instabuild)) {
            offhand.shrink(betCount);
        }

        double roll = Mth.nextDouble(serverLevel.random, 0.0, 1.0);
        int payoutCount;
        String resultSound;
        if (roll <= chances * 0.15) {
            payoutCount = Math.max(0, (int) (betCount * rolls * 0.5));
            resultSound = "terramity:fruit";
            SlotMachineLemonsProcedure.execute(serverLevel, x, y, z, entity);
        } else if (roll <= chances * 0.25) {
            payoutCount = betCount;
            resultSound = "terramity:fruit";
            SlotMachineCherriesProcedure.execute(serverLevel, x, y, z, entity);
        } else if (roll <= chances) {
            payoutCount = Math.max(0, (int) (betCount * rolls));
            resultSound = "terramity:jackpot";
            SlotMachineWinAnimationProcedure.execute(serverLevel, x, y, z, entity);
        } else {
            payoutCount = 0;
            resultSound = "terramity:fail";
            SlotMachineLoseAnimationProcedure.execute(serverLevel, x, y, z, entity);
        }

        final long sessionToken = token;
        final int finalPayout = payoutCount;
        final String finalResultSound = resultSound;
        final ItemStack payoutTemplate = betTemplate.copy();

        playSound(serverLevel, pos, "block.note_block.chime", 1.5F, 1.1F);

        TerramityMod.queueServerWork(20, () -> {
            if (isValidSession(serverLevel, pos, sessionToken)) {
                playSound(serverLevel, pos, "terramity:slots", 1.5F, 1.0F);
            }
        });
        TerramityMod.queueServerWork(90, () -> {
            if (isValidSession(serverLevel, pos, sessionToken)) {
                playSound(serverLevel, pos, "block.note_block.bass", 1.5F, 0.5F);
            }
        });
        TerramityMod.queueServerWork(110, () -> {
            if (isValidSession(serverLevel, pos, sessionToken)) {
                playSound(serverLevel, pos, "block.note_block.bass", 1.5F, 0.7F);
            }
        });
        TerramityMod.queueServerWork(136, () -> {
            if (isValidSession(serverLevel, pos, sessionToken)) {
                playSound(serverLevel, pos, "block.note_block.bass", 1.5F, 0.9F);
            }
        });
        TerramityMod.queueServerWork(145, () -> {
            if (!isValidSession(serverLevel, pos, sessionToken)) {
                return;
            }
            playSound(serverLevel, pos, finalResultSound, 1.5F, 1.0F);
        });
        if (finalPayout > 0) {
            TerramityMod.queueServerWork(160, () -> {
                if (!isValidSession(serverLevel, pos, sessionToken)) {
                    return;
                }
                playSound(serverLevel, pos, "terramity:coin_rattle", 1.5F, 1.0F);
                serverLevel.sendParticles(TerramityModParticleTypes.COIN_DISPENSED.get(), pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 70, 0.0, 0.0, 0.0, 0.15);
                TmWave2Helper.spawnMergedItemStack(serverLevel, pos.getX() + 0.5, pos.getY() + 2.0, pos.getZ() + 0.5, payoutTemplate, finalPayout, 10);
            });
        }
        TerramityMod.queueServerWork(205, () -> {
            if (!isValidSession(serverLevel, pos, sessionToken)) {
                return;
            }
            BlockEntity currentBe = serverLevel.getBlockEntity(pos);
            if (currentBe != null) {
                CompoundTag tag = currentBe.getPersistentData();
                tag.putBoolean("rolling", false);
                tag.remove(TAG_ROLL_START);
                tag.remove(TAG_ROLL_TOKEN);
                tag.remove(TAG_BET_STACK);
                currentBe.setChanged();
            }
            playSound(serverLevel, pos, "block.note_block.chime", 1.5F, 0.7F);
            BlockState currentState = serverLevel.getBlockState(pos);
            if (currentState.getBlock().getStateDefinition().getProperty("animation") instanceof IntegerProperty intProp) {
                serverLevel.setBlock(pos, currentState.setValue(intProp, 0), 3);
            } else {
                serverLevel.sendBlockUpdated(pos, currentState, currentState, 3);
            }
        });
    }

    private static boolean isValidSession(ServerLevel level, BlockPos pos, long expectedToken) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        if (!level.getBlockState(pos).is(TerramityModBlocks.SLOT_MACHINE.get())) {
            return false;
        }
        BlockEntity be = level.getBlockEntity(pos);
        return be != null && be.getPersistentData().getLong(TAG_ROLL_TOKEN) == expectedToken;
    }

    private static void playSound(ServerLevel level, BlockPos pos, String soundId, float volume, float pitch) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(soundId));
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
        }
    }
}
