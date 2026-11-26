package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.FatefulCoinProcProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 修正 FatefulCoinProcProcedure 判定逻辑：
 * 配合禁用 FatefulCoinBackwardsProcedure，使无攻击源的环境伤害也能正常对佩戴者生效一次 50% 概率 1.5 倍判定，杜绝双倍叠乘。
 */
@Mixin(value = FatefulCoinProcProcedure.class, remap = false)
public abstract class FatefulCoinProcFixMixin {
    private static final ResourceLocation COIN_SOUND = new ResourceLocation("terramity", "coin_rattle");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;D)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$unifiedCoinRoll(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, double amount, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide()) {
            return;
        }
        if (event instanceof LivingHurtEvent hurt && (hurt.isCanceled() || hurt.getAmount() <= 0.0F)) {
            return;
        }
        boolean attackerHasCoin = sourceentity instanceof LivingEntity attacker
                && CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.FATEFUL_COIN.get(), attacker).isPresent();
        boolean defenderHasCoin = entity instanceof LivingEntity defender
                && CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.FATEFUL_COIN.get(), defender).isPresent();

        if (!attackerHasCoin && !defenderHasCoin) {
            return;
        }
        RandomSource random = RandomSource.create();
        if (Mth.nextDouble(random, 0.0, 1.0) < 0.5) {
            if (event instanceof LivingHurtEvent hurt) {
                hurt.setAmount((float) (hurt.getAmount() * 1.5));
            }
            if (world instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(
                        TerramityModParticleTypes.COIN_PARTICLE.get(),
                        x, y + entity.getBbWidth() / 2.0F, z,
                        16,
                        entity.getBbWidth() / 2.5,
                        entity.getEyeHeight() / 2.5,
                        entity.getBbWidth() / 2.5,
                        0.025
                );
            }
            TmWave3Helper.playSoundServer(world, x, y, z, COIN_SOUND, SoundSource.PLAYERS, 1.0F, (float) Mth.nextDouble(random, 0.95, 1.05));
        }
    }
}
