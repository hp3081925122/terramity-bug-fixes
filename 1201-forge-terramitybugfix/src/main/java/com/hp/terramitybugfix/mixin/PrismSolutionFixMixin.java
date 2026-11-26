package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.Map;
import net.mcreator.terramity.init.TerramityModEnchantments;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.PrismSolutionMobplayerCollidesBlockProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复棱镜溶液（PrismSolution）碰撞普通附魔物品时每 tick 无休止播放音效与发送 25 个粒子包的风暴问题：
 * 仅在确实清除了诅咒附魔（哑火/绑定/消失诅咒）时才播放音效和粒子。
 */
@Mixin(value = PrismSolutionMobplayerCollidesBlockProcedure.class, remap = false)
public abstract class PrismSolutionFixMixin {
    private static final ResourceLocation BOTTLEPOP_SOUND = new ResourceLocation("terramity", "bottlepop");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$onlyTriggerOnCurseRemoval(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (entity instanceof LivingEntity living && !living.hasEffect(MobEffects.REGENERATION)) {
            living.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 30, 1));
        }
        if (entity instanceof ItemEntity itemEntity && itemEntity.isAlive() && !itemEntity.isRemoved()) {
            ItemStack stack = itemEntity.getItem();
            if (stack.isEmpty() || !stack.isEnchanted()) {
                return;
            }
            Map<Enchantment, Integer> enchants = EnchantmentHelper.getEnchantments(stack);
            boolean removed = false;
            if (enchants.remove(TerramityModEnchantments.CURSE_OF_MISFIRING.get()) != null) {
                removed = true;
            }
            if (enchants.remove(Enchantments.BINDING_CURSE) != null) {
                removed = true;
            }
            if (enchants.remove(Enchantments.VANISHING_CURSE) != null) {
                removed = true;
            }
            if (removed) {
                EnchantmentHelper.setEnchantments(enchants, stack);
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(BOTTLEPOP_SOUND);
                if (sound != null) {
                    serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.NEUTRAL, 2.0F, (float) Mth.nextDouble(serverLevel.random, 0.9, 1.1));
                }
                serverLevel.sendParticles(TerramityModParticleTypes.GALICK_GUN_PARTICLE.get(), x, y, z, 25, 0.0, 0.0, 0.0, 0.15);
            }
        }
    }
}
