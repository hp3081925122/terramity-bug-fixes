package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import java.util.ArrayList;
import java.util.List;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.ConductiteArmorSetProcProcedure;
import net.mcreator.terramity.procedures.PrismaticRingMathProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 ConductiteArmorSetProcProcedure：
 * 原代码调用 removeAllEffects() 会把全部增益与饰品/技能冷却计时器一并清空（可用来白嫖归零冷却）。
 * 改为仅清除负面状态效果（MobEffectCategory.HARMFUL）与火焰，保留有益 Buff 与冷却状态。
 */
@Mixin(value = ConductiteArmorSetProcProcedure.class, remap = false)
public abstract class ConductiteArmorSetFixMixin {
    private static final ResourceLocation MAGIC_SOUND = new ResourceLocation("terramity", "generic_magic");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$cleanseHarmfulOnly(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide()) {
            return;
        }
        TmWave3Helper.playSoundServer(world, x, y, z, MAGIC_SOUND, SoundSource.PLAYERS, 2.0F, 1.0F);
        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(TerramityModParticleTypes.GOLD_GLITTER.get(), x, y + 1.0, z, 16, 0.2, 0.35, 0.2, 0.2);
            serverLevel.sendParticles(TerramityModParticleTypes.ELECTRIC_SHOCK_PARTICLE.get(), x, y + 1.0, z, 16, 0.2, 0.35, 0.2, 0.2);
        }
        if (entity instanceof LivingEntity lv) {
            List<MobEffect> toRemove = new ArrayList<>();
            for (MobEffectInstance inst : lv.getActiveEffects()) {
                if (inst.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                    toRemove.add(inst.getEffect());
                }
            }
            for (MobEffect effect : toRemove) {
                lv.removeEffect(effect);
            }
            lv.clearFire();
            int cd = Math.max(1, (int) (3600.0 * PrismaticRingMathProcedure.execute(lv)));
            lv.addEffect(new MobEffectInstance(TerramityModMobEffects.ARMOR_SET_ABILITY_COOLDOWN.get(), cd, 0));
        }
    }
}
