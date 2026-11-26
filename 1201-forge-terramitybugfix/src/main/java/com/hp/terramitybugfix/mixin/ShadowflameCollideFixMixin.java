package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.ShadowflameEntityCollidesInTheBlockProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复暗影火实体碰撞（ShadowflameEntityCollidesInTheBlockProcedure）：
 * 1. 保护具备防火属性（isFireResistant，如下界合金装备/下界之星）的掉落物不被直接抹除；
 * 2. 修复写反的 world.isClientSide() 音效判断，使其在服务端正确广播熄灭音效。
 */
@Mixin(value = ShadowflameEntityCollidesInTheBlockProcedure.class, remap = false)
public abstract class ShadowflameCollideFixMixin {
    private static final ResourceLocation SOUND_EXTINGUISH = new ResourceLocation("minecraft", "block.fire.extinguish");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$protectFireResistantItems(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (entity instanceof ItemEntity itemEntity) {
            if (itemEntity.isRemoved() || itemEntity.fireImmune() || itemEntity.getItem().getItem().isFireResistant()) {
                return;
            }
            itemEntity.discard();
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_EXTINGUISH);
            if (sound != null) {
                serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.BLOCKS, 0.15F, 1.0F);
            }
            return;
        }
        entity.hurt(new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.IN_FIRE)), 1.0F);
        entity.setSecondsOnFire(8);
        if (entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(TerramityModMobEffects.NYXIUM_FIRE.get(), 160, 0, true, true));
        }
    }
}
