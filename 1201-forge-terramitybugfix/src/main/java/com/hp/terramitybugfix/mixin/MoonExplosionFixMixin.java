package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import com.hp.terramitybugfix.util.TmWave2Helper;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.MoonExplosionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化月球爆炸雨（MoonExplosionProcedure）：
 * 1. 用原生 FallingBlockEntity 与 ItemEntity API 替代 95~134 次 /summon 命令解析；
 * 2. 提前计算循环次数（避免循环条件每轮重复随机）并修复原版把 Motion 错写进 Item 子标签导致初速度完全失效的问题；
 * 3. 下落月石方块在禁止破坏/放置地形规则下不强行落地破坏玩家建筑（cancelDrop=true）。
 */
@Mixin(value = MoonExplosionProcedure.class, remap = false)
public abstract class MoonExplosionFixMixin {
    private static final ResourceLocation SOUND_MOON = new ResourceLocation("terramity", "moon_exploding");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$nativeMoonRain(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        double xPos = x + 0.5;
        double zPos = z + 0.5;
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_MOON);
        if (sound != null) {
            serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.BLOCKS, 12.0F, 1.0F);
        }

        Vec3 center = new Vec3(xPos, y + 1.0, zPos);
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(40.0), LivingEntity::isAlive)) {
            target.addEffect(new MobEffectInstance(TerramityModMobEffects.TREMBLING.get(), 60, 0));
        }

        RandomSource rand = serverLevel.random;
        boolean allowBlockPlace = TmBugfixHelpers.canTerramityExplosiveBreakBlocks(serverLevel);
        BlockState moonstoneState = TerramityModBlocks.MOONSTONE.get().defaultBlockState();
        int blockCount = Mth.nextInt(rand, 30, 40);
        for (int i = 0; i < blockCount; i++) {
            Vec3 motion = new Vec3(Mth.nextDouble(rand, -1.5, 1.5), Mth.nextDouble(rand, -1.0, 1.0), Mth.nextDouble(rand, -1.5, 1.5));
            TmWave2Helper.spawnSafeFallingBlock(serverLevel, xPos, 320.0, zPos, moonstoneState, motion, !allowBlockPlace);
        }

        int rockCount = Mth.nextInt(rand, 60, 90);
        for (int i = 0; i < rockCount; i++) {
            double sx = xPos + Mth.nextDouble(rand, -55.0, 55.0);
            double sz = zPos + Mth.nextDouble(rand, -55.0, 55.0);
            ItemEntity item = new ItemEntity(serverLevel, sx, 320.0, sz, new ItemStack(TerramityModItems.MOONSTONE_ROCK.get()));
            item.setDeltaMovement(Mth.nextDouble(rand, -1.5, 1.5), Mth.nextDouble(rand, -1.0, 1.0), Mth.nextDouble(rand, -1.5, 1.5));
            serverLevel.addFreshEntity(item);
        }

        int opalCount = Mth.nextInt(rand, 2, 4);
        for (int i = 0; i < opalCount; i++) {
            double sx = xPos + Mth.nextDouble(rand, -55.0, 55.0);
            double sz = zPos + Mth.nextDouble(rand, -55.0, 55.0);
            ItemEntity item = new ItemEntity(serverLevel, sx, 320.0, sz, new ItemStack(TerramityModItems.OPALINE_MOONSTONE.get()));
            item.setDeltaMovement(Mth.nextDouble(rand, -1.5, 1.5), Mth.nextDouble(rand, -1.0, 1.0), Mth.nextDouble(rand, -1.5, 1.5));
            serverLevel.addFreshEntity(item);
        }
    }
}
