package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.FocusScarfReviveProcedure;
import net.mcreator.terramity.procedures.PrismaticRingMathProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 修复 FocusScarfReviveProcedure：尊重 /kill、虚空伤害及已被其他饰品取消的死亡事件，并限定服务端执行。
 */
@Mixin(value = FocusScarfReviveProcedure.class, remap = false)
public abstract class FocusScarfFixMixin {
    private static final ResourceLocation TOTEM_SOUND = new ResourceLocation("minecraft", "item.totem.use");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$safeFocusScarfRevive(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity lv) || world == null || world.isClientSide()) {
            return;
        }
        if (event instanceof LivingDeathEvent lde) {
            if (lde.isCanceled() || lde.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
        }
        if (CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.FOCUS_SCARF.get(), lv).isPresent()
                && !lv.hasEffect(TerramityModMobEffects.ABILITY_COOLDOWN.get())) {
            if (event != null && event.isCancelable()) {
                event.setCanceled(true);
            } else if (event != null && event.hasResult()) {
                event.setResult(Event.Result.DENY);
            }
            lv.setHealth(1.0F);
            TmWave3Helper.playSoundServer(world, x, y, z, TOTEM_SOUND, SoundSource.NEUTRAL, 1.0F, 1.0F);
            if (world instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.HEART, x, y + 1.0, z, 10, 0.24, 0.5, 0.24, 0.12);
                serverLevel.sendParticles(ParticleTypes.SMOKE, x, y + 1.0, z, 10, 0.24, 0.5, 0.24, 0.12);
            }
            int cd = Math.max(1, (int) (2400.0 * PrismaticRingMathProcedure.execute(lv)));
            lv.addEffect(new MobEffectInstance(TerramityModMobEffects.ABILITY_COOLDOWN.get(), cd, 0));
        }
    }
}
