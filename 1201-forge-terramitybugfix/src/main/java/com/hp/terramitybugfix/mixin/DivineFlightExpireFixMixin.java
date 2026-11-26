package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.DivineFlightEffectExpiresProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 修复神圣飞行到期（DivineFlightEffectExpiresProcedure）：
 * 1. 仅在自然到期且非续期刷新时触发伊卡洛斯天雷，不再因喝牛奶或续期误杀；
 * 2. 排除创造与旁观者，仅收回本模组授予的飞行权，避免剥夺旁观者与其他飞行模组能力；
 * 3. 5 tick 延迟回调复检存活、模式与当前效果状态。
 */
@Mixin(value = DivineFlightEffectExpiresProcedure.class, remap = false)
public abstract class DivineFlightExpireFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeDivineFlightExpire(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide()) {
            return;
        }
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            player.getPersistentData().remove(TmEffectFixHelper.DF_GRANTED_KEY);
            return;
        }

        // 若是刷新续期（仍持有效果），绝不收回飞行或触发惩罚
        if (entity instanceof LivingEntity lv && lv.hasEffect(TerramityModMobEffects.DIVINE_FLIGHT.get())) {
            return;
        }

        // 仅在自然过期时触发伊卡洛斯的傲慢露天雷劈惩罚
        if (TmEffectFixHelper.isNaturallyExpiring(TerramityModMobEffects.DIVINE_FLIGHT.get())
                && entity instanceof LivingEntity lv
                && lv.isAlive()
                && CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.HUBRIS_OF_ICARUS.get(), lv).isPresent()
                && world.canSeeSkyFromBelowWater(BlockPos.containing(x, y, z))) {
            entity.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.LIGHTNING_BOLT)), 5000.0F);
            if (world instanceof ServerLevel serverLevel) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
                if (bolt != null) {
                    bolt.moveTo(Vec3.atBottomCenterOf(BlockPos.containing(x, y, z)));
                    bolt.setVisualOnly(true);
                    serverLevel.addFreshEntity(bolt);
                }
            }
        }

        if (entity instanceof Player player) {
            TmEffectFixHelper.revokeDivineFlightIfGranted(player, false);
            TerramityMod.queueServerWork(5, () -> {
                if (player.isAlive() && !player.isRemoved()
                        && !player.hasEffect(TerramityModMobEffects.DIVINE_FLIGHT.get())) {
                    TmEffectFixHelper.revokeDivineFlightIfGranted(player, true);
                }
            });
        }
    }
}
