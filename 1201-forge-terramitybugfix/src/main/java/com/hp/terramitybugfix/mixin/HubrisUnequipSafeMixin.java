package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.HubrisOfIcarusBaubleIsUnequippedProcedure;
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

/**
 * 修复摘下伊卡洛斯的傲慢饰品（HubrisOfIcarusBaubleIsUnequippedProcedure）：
 * 排除旁观者与创造模式，仅收回本模组授予的飞行权，避免破坏旁观者与其他飞行模组。
 */
@Mixin(value = HubrisOfIcarusBaubleIsUnequippedProcedure.class, remap = false)
public abstract class HubrisUnequipSafeMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeHubrisUnequip(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide()) {
            return;
        }
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return;
        }
        if (entity instanceof LivingEntity lv && lv.hasEffect(TerramityModMobEffects.DIVINE_FLIGHT.get())) {
            if (entity instanceof Player player) {
                TmEffectFixHelper.revokeDivineFlightIfGranted(player, true);
            }
            if (world.canSeeSkyFromBelowWater(BlockPos.containing(x, y, z))) {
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
        }
    }
}
