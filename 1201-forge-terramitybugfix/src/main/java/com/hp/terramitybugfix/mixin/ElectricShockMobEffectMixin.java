package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.potion.ElectricShockEffectMobEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复电击效果（ElectricShockEffectMobEffect）：
 * 将周期性电击伤害从脱离生命周期的 queueServerWork 递归链迁入标准 applyEffectTick（每 10 tick 一次），
 * 使喝牛奶/免疫/实体死亡立即中止电击，杜绝死后任务泄漏、多链叠加与粗暴覆写 invulnerableTime。
 */
@Mixin(ElectricShockEffectMobEffect.class)
public abstract class ElectricShockMobEffectMixin extends MobEffect {
    @Unique
    private static final ResourceKey<net.minecraft.world.damagesource.DamageType> TERRAMITYBUGFIX$ELECTRIC_SHOCK_KEY =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("terramity", "electric_shock"));

    protected ElectricShockMobEffectMixin(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Inject(method = "applyEffectTick", at = @At("TAIL"))
    private void terramitybugfix$periodicElectricShock(LivingEntity entity, int amplifier, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        if (entity == null || entity.level().isClientSide() || !entity.isAlive()) {
            return;
        }
        MobEffectInstance inst = entity.getEffect(TerramityModMobEffects.ELECTRIC_SHOCK_EFFECT.get());
        if (inst == null || inst.getDuration() % 10 != 0) {
            return;
        }
        Level level = entity.level();
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("terramity:electric_shock"));
        if (sound != null) {
            float pitch = (float) Mth.nextDouble(level.getRandom(), 0.85, 1.15);
            level.playSound(null, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), sound, SoundSource.NEUTRAL, 1.0F, pitch);
        }
        DamageSource source = new DamageSource(
                level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TERRAMITYBUGFIX$ELECTRIC_SHOCK_KEY)
        );
        entity.hurt(source, 2.0F);
    }
}
