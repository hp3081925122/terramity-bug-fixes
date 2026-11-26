package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.procedures.NyxsNecklaceWhileBaubleIsEquippedTickProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 NyxsNecklaceWhileBaubleIsEquippedTickProcedure：
 * 同珍珠项链改为服务端每 10 tick 消耗 15 经验点补充饱食度，并完整保留夜间生命恢复 I 效果。
 */
@Mixin(value = NyxsNecklaceWhileBaubleIsEquippedTickProcedure.class, remap = false)
public abstract class NyxsNecklaceFixMixin {
    private static final ResourceLocation EAT_SOUND = new ResourceLocation("minecraft", "entity.generic.eat");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$fairNyxsNecklace(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || !(world instanceof Level level) || level.isClientSide()) {
            return;
        }
        if (entity instanceof Player player && (player.tickCount % 10) == 0) {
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
        if (!level.isDay() && entity instanceof LivingEntity lv && !lv.hasEffect(MobEffects.REGENERATION)) {
            lv.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0, true, false));
        }
    }
}
