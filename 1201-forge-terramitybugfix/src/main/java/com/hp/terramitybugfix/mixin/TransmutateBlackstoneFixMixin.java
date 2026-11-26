package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.TransmutateBlackstoneProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复黑石转化（TransmutateBlackstoneProcedure）：
 * 缓存 TagKey 避免 6 万次循环重复分配，且 110 tick 后仅在区块已加载且原位仍是冥河之血时才还原，避免覆盖玩家建筑。
 */
@Mixin(value = TransmutateBlackstoneProcedure.class, remap = false)
public abstract class TransmutateBlackstoneFixMixin {
    private static final TagKey<Block> TRANSMUTABLE_TAG = BlockTags.create(new ResourceLocation("terramity", "transmutable"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeTransmute(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!serverLevel.isLoaded(pos)) {
            return;
        }
        BlockState existing = serverLevel.getBlockState(pos);
        if (!existing.is(TRANSMUTABLE_TAG) || existing.hasBlockEntity()) {
            return;
        }
        serverLevel.setBlock(pos, TerramityModBlocks.STYGIAN_BLOOD.get().defaultBlockState(), 3);
        serverLevel.sendParticles(TerramityModParticleTypes.STYGIAN_PARTICLE.get(), x + 0.5, y + 1.0, z + 0.5, 5, 0.5, 0.0, 0.5, 0.0);

        TerramityMod.queueServerWork(110, () -> {
            if (!serverLevel.isLoaded(pos) || !serverLevel.getBlockState(pos).is(TerramityModBlocks.STYGIAN_BLOOD.get())) {
                return;
            }
            BlockState restored;
            if (Mth.nextInt(serverLevel.random, 1, 3) == 1) {
                restored = TerramityModBlocks.REINFORCED_BLACKSTONE_TILES.get().defaultBlockState();
            } else if (Mth.nextInt(serverLevel.random, 1, 3) == 1) {
                restored = TerramityModBlocks.BRIMSLAG.get().defaultBlockState();
            } else {
                restored = Blocks.BLACKSTONE.defaultBlockState();
            }
            serverLevel.setBlock(pos, restored, 3);
            serverLevel.sendParticles(TerramityModParticleTypes.STYGIAN_PARTICLE.get(), x + 0.5, y + 1.0, z + 0.5, 5, 0.5, 0.0, 0.5, 0.0);
        });
    }
}
