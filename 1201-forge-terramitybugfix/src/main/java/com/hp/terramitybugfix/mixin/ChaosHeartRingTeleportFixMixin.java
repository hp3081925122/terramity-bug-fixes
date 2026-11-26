package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import java.util.Set;
import java.util.UUID;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.ChaosHeartRingTeleportProcedure;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 修复 ChaosHeartRingTeleportProcedure 两处高危缺陷：
 * 1. 杜绝同时佩戴其他主动饰品时利用无目标清除 ABILITY_COOLDOWN 达成全饰品 0 秒冷却漏洞；
 * 2. 将 24 次重复 UUID 实体查询与 4 次重复光线追踪合并为单次查找与单次追踪，并校验 30 秒过期时间戳与目标存活。
 */
@Mixin(value = ChaosHeartRingTeleportProcedure.class, remap = false)
public abstract class ChaosHeartRingTeleportFixMixin {
    private static final ResourceLocation WARP_SOUND = new ResourceLocation("terramity", "super_sniffer_warp");
    private static volatile Set<Item> OTHER_ACTIVE_CURIOS;

    private static boolean hasOtherActiveCurio(LivingEntity lv) {
        Set<Item> others = OTHER_ACTIVE_CURIOS;
        if (others == null) {
            others = Set.of(
                    TerramityModItems.ALL_SEEING_SCARF.get(),
                    TerramityModItems.WEIGHTED_DIE.get(),
                    TerramityModItems.DIVERGENCY_GAUNTLET.get(),
                    TerramityModItems.GAIAS_GRACE.get(),
                    TerramityModItems.POWER_BRACELETS.get(),
                    TerramityModItems.THE_PILL.get(),
                    TerramityModItems.ADRENALINE_TABLETS.get(),
                    TerramityModItems.FERMENTED_APPLE_CIDER.get(),
                    TerramityModItems.MELATONIN_GUMMIES.get(),
                    TerramityModItems.ULTRA_SNIFFER_FUR.get(),
                    TerramityModItems.CRYSTAL_HEART.get(),
                    TerramityModItems.CARDBOARD_POP_UP_FORT.get(),
                    TerramityModItems.ANALEPTIC_AMPHORA.get(),
                    TerramityModItems.SHINOBIS_SUBSTITUTE.get(),
                    TerramityModItems.BURNING_SPIRIT_RING.get(),
                    TerramityModItems.MORPHINE_PILLS.get(),
                    TerramityModItems.AMP_SHIELD.get(),
                    TerramityModItems.NULL_SCARF.get(),
                    TerramityModItems.IBUPROFEN_CAPSULES.get(),
                    TerramityModItems.GIANT_SNIFFERS_HOOF.get(),
                    TerramityModItems.POCKET_UNIVERSE.get(),
                    TerramityModItems.ENERGIZED_CORE.get(),
                    TerramityModItems.HELLROK_GAUNTLET.get(),
                    TerramityModItems.ARCHANGEL_HALO.get(),
                    TerramityModItems.DRAGON_BAND.get(),
                    TerramityModItems.DEVILS_DICE.get(),
                    TerramityModItems.CYBER_GLASSES.get()
            );
            OTHER_ACTIVE_CURIOS = others;
        }
        return CuriosApi.getCuriosHelper().findFirstCurio(lv, stack -> !stack.isEmpty() && OTHER_ACTIVE_CURIOS.contains(stack.getItem())).isPresent();
    }

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeChaosHeartTeleport(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity lv) || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        String uuidStr = lv.getPersistentData().getString("chaosHeartEntity");
        long expireAt = lv.getPersistentData().getLong("chaosHeartExpireTick");
        Entity target = null;
        if (!uuidStr.isEmpty() && !"noEntity".equals(uuidStr) && (expireAt == 0L || serverLevel.getGameTime() <= expireAt)) {
            try {
                target = serverLevel.getEntity(UUID.fromString(uuidStr));
            } catch (IllegalArgumentException ignored) {
                target = null;
            }
        }
        if (target instanceof LivingEntity livingTarget && livingTarget.isAlive() && !livingTarget.isRemoved()) {
            Vec3 eyePos = livingTarget.getEyePosition(1.0F);
            Vec3 backPos = eyePos.add(livingTarget.getViewVector(1.0F).scale(-3.0));
            BlockPos destBlock = livingTarget.level().clip(new ClipContext(eyePos, backPos, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, livingTarget)).getBlockPos();
            double destX = destBlock.getX() + 0.5;
            double destY = livingTarget.getY();
            double destZ = destBlock.getZ() + 0.5;

            lv.resetFallDistance();
            lv.setDeltaMovement(Vec3.ZERO);
            lv.hurtMarked = true;
            lv.teleportTo(destX, destY, destZ);
            if (lv instanceof ServerPlayer sp) {
                sp.connection.teleport(destX, destY, destZ, lv.getYRot(), lv.getXRot());
            }
            lv.lookAt(EntityAnchorArgument.Anchor.EYES, livingTarget.position());
            lv.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12, 0, false, false));
            TmWave3Helper.playSoundServer(serverLevel, lv.getX(), lv.getY(), lv.getZ(), WARP_SOUND, SoundSource.PLAYERS, 2.0F, 1.0F);
        } else {
            // 仅当未同时佩戴其他主动饰品时返还冷却，杜绝 0 秒无限刷全饰品主动技能漏洞
            if (!hasOtherActiveCurio(lv)) {
                lv.removeEffect(TerramityModMobEffects.ABILITY_COOLDOWN.get());
            }
        }
    }
}
