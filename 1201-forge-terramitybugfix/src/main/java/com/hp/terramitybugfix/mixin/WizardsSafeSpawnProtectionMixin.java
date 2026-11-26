package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.procedures.WizardsSafeSpawnProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 保护双子巫师防卡墙清场（WizardsSafeSpawnProcedure）：
 * 缓存 TagKey 消除 1,331 次循环分配，同时保护基岩、不可破坏方块、容器及已为空气的位置。
 */
@Mixin(value = WizardsSafeSpawnProcedure.class, remap = false)
public abstract class WizardsSafeSpawnProtectionMixin {
    private static final TagKey<Block> WIZARDS_SAFE_TAG = BlockTags.create(new ResourceLocation("terramity", "wizards_safe"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeClearSpawnArea(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        int bx = (int) Math.floor(x);
        int by = (int) Math.floor(y);
        int bz = (int) Math.floor(z);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = -5; dy <= 5; dy++) {
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    cursor.set(bx + dx, by + dy, bz + dz);
                    if (!serverLevel.isLoaded(cursor)) {
                        continue;
                    }
                    BlockState state = serverLevel.getBlockState(cursor);
                    if (state.is(WIZARDS_SAFE_TAG) || TmWave2Helper.isProtectedFromMassDestruction(serverLevel, cursor, state)) {
                        continue;
                    }
                    serverLevel.setBlock(cursor, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }
}
