package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import java.util.Map;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.PerishStaffRightclickedProcedure;
import net.mcreator.terramity.procedures.QuickerCoolingCooldownReductionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 PerishStaffRightclickedProcedure：
 * 原代码即使右键普通石头、泥土等非目标方块也会白白扣除法杖耐久；现改为仅在真正转化基岩或基岩黑物质矿时扣除耐久与施加冷却。
 */
@Mixin(value = PerishStaffRightclickedProcedure.class, remap = false)
public abstract class PerishStaffFixMixin {
    private static final ResourceLocation TRANSMUTE_SOUND = new ResourceLocation("terramity", "transmute");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$onlyDamageOnTransmute(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || itemstack == null || itemstack.isEmpty()) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        BlockState current = world.getBlockState(pos);
        if (!current.canOcclude()) {
            return;
        }
        Block targetBlock = null;
        if (current.is(TerramityModBlocks.BEDROCK_BLACK_MATTER_ORE.get())) {
            targetBlock = TerramityModBlocks.DECAYED_BLACK_MATTER_ORE.get();
        } else if (current.is(Blocks.BEDROCK)) {
            targetBlock = TerramityModBlocks.DECAYED_BEDROCK.get();
        }
        if (targetBlock == null) {
            return;
        }
        if (entity instanceof Player player) {
            player.getCooldowns().addCooldown(itemstack.getItem(), Math.max(1, (int) (100.0 * QuickerCoolingCooldownReductionProcedure.execute(world, itemstack))));
        }
        if (entity instanceof LivingEntity lv) {
            if (lv.getMainHandItem().is(itemstack.getItem())) {
                lv.swing(InteractionHand.MAIN_HAND, true);
            } else if (lv.getOffhandItem().is(itemstack.getItem())) {
                lv.swing(InteractionHand.OFF_HAND, true);
            }
        }
        if (!world.isClientSide()) {
            BlockState next = copyMatchingProperties(current, targetBlock.defaultBlockState());
            world.setBlock(pos, next, 3);
            if (world instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(TerramityModParticleTypes.STYGIAN_PARTICLE.get(), x + 0.5, y + 0.5, z + 0.5, 10, 0.25, 0.25, 0.25, 0.0);
            }
            TmWave3Helper.playSoundServer(world, x, y, z, TRANSMUTE_SOUND, SoundSource.BLOCKS, 1.0F, (float) Mth.nextDouble(RandomSource.create(), 0.8, 1.0));
            if (!(entity instanceof Player p && p.getAbilities().instabuild)) {
                if (itemstack.hurt(1, RandomSource.create(), null)) {
                    itemstack.shrink(1);
                    itemstack.setDamageValue(0);
                }
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState copyMatchingProperties(BlockState oldState, BlockState newState) {
        BlockState result = newState;
        for (Map.Entry<Property<?>, Comparable<?>> entry : oldState.getValues().entrySet()) {
            Property prop = result.getBlock().getStateDefinition().getProperty(entry.getKey().getName());
            if (prop != null && result.hasProperty(prop)) {
                try {
                    result = result.setValue(prop, (Comparable) entry.getValue());
                } catch (Exception ignored) {
                }
            }
        }
        return result;
    }
}
