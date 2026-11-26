package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.procedures.PearlsOfPersephoneWhileBaubleIsEquippedTickProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 PearlsOfPersephoneWhileBaubleIsEquippedTickProcedure：
 * 原代码每 tick 扣除 1 整个经验等级（每秒清空 20 级，高等级瞬间蒸发上万经验点）且双端同时触发。
 * 改为仅服务端每 10 tick 扣除 15 经验点补充 1 点饱食度，并在满食时恢复 10.0F 饱和度。
 */
@Mixin(value = PearlsOfPersephoneWhileBaubleIsEquippedTickProcedure.class, remap = false)
public abstract class PearlsOfPersephoneFixMixin {
    private static final ResourceLocation EAT_SOUND = new ResourceLocation("minecraft", "entity.generic.eat");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$fairXpToFood(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof Player player) || world == null || world.isClientSide() || (player.tickCount % 10) != 0) {
            return;
        }
        if (player.getFoodData().getFoodLevel() < 20 && (player.totalExperience >= 15 || player.experienceLevel > 0)) {
            player.giveExperiencePoints(-15);
            int nextFood = Math.min(20, player.getFoodData().getFoodLevel() + 1);
            player.getFoodData().setFoodLevel(nextFood);
            if (nextFood == 20) {
                player.getFoodData().setSaturation(10.0F);
            }
            TmWave3Helper.playSoundServer(world, x, y, z, EAT_SOUND, SoundSource.PLAYERS, 1.0F, (float) Mth.nextDouble(RandomSource.create(), 0.9, 1.1));
        }
    }
}
