package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.PhasingEffectExpiresProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复相位效果过期（PhasingEffectExpiresProcedure）：
 * 不再调用 Entity#setInvulnerable(false) 破坏原本无敌的实体，并跳过刷新续期触发。
 */
@Mixin(value = PhasingEffectExpiresProcedure.class, remap = false)
public abstract class PhasingExpireSafeMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safePhasingExpire(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide()) {
            return;
        }
        if (entity instanceof LivingEntity lv && lv.hasEffect(TerramityModMobEffects.PHASING.get())) {
            return;
        }
        if (world instanceof Level level) {
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("terramity:null-dice"));
            if (sound != null) {
                level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.PLAYERS, 2.0F, 1.2F);
            }
        }
        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(TerramityModParticleTypes.ANTIMATTER.get(), x, y + 1.0, z, 22, 0.2, 0.35, 0.2, 0.2);
        }
    }
}
