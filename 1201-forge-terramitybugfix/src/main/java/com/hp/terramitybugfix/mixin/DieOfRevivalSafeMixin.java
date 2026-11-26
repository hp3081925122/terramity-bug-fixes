package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.DieOfRevivalMathProcedure;
import net.mcreator.terramity.procedures.DieOfRevivalReviveProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 隔离 DieOfRevivalReviveProcedure 中对 Minecraft.getInstance().gameRenderer.displayItemActivation 的直接引用：
 * 通过 HEAD 完整接管并在客户端分支改用 DistExecutor 安全桥接，杜绝专用服务端因加载客户端类而崩溃。
 */
@Mixin(value = DieOfRevivalReviveProcedure.class, remap = false)
public abstract class DieOfRevivalSafeMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$safeDieOfRevival(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        ci.cancel();
        if (entity == null || world == null) {
            return;
        }
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles) && event instanceof LivingDeathEvent lde) {
            if (lde.isCanceled() || lde.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
        }
        if (entity instanceof LivingEntity lv
                && CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.DIE_OF_REVIVAL.get(), lv).isPresent()
                && Mth.nextDouble(RandomSource.create(), 0.0, 1.0) < DieOfRevivalMathProcedure.execute(entity)) {
            if (event != null && event.isCancelable()) {
                event.setCanceled(true);
            } else if (event != null && event.hasResult()) {
                event.setResult(Event.Result.DENY);
            }

            if (!world.isClientSide() && world instanceof Level level) {
                BlockPos pos = BlockPos.containing(x, y, z);
                SoundEvent critSound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("terramity", "true-crit"));
                if (critSound != null) {
                    level.playSound(null, pos, critSound, SoundSource.NEUTRAL, 1.0F, 1.0F);
                }
                SoundEvent totemSound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("minecraft", "item.totem.use"));
                if (totemSound != null) {
                    level.playSound(null, pos, totemSound, SoundSource.NEUTRAL, 1.0F, 1.0F);
                }
            }

            if (world instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(TerramityModParticleTypes.REVIVAL_DIE.get(), x, y + 1.0, z, 16, 0.2, 0.4, 0.2, 0.05);
                serverLevel.sendParticles(ParticleTypes.HEART, x, y + 1.0, z, 16, 0.2, 0.4, 0.2, 0.05);
            }

            lv.setHealth(4.0F);
            if (!lv.level().isClientSide()) {
                lv.addEffect(new MobEffectInstance(TerramityModMobEffects.ABILITY_COOLDOWN.get(), 60, 0, false, false));
            }
            if (world.isClientSide()) {
                TmBugfixHelpers.displayItemActivationSafe(new ItemStack(TerramityModItems.DIE_OF_REVIVAL.get()));
            }
        }
    }
}
