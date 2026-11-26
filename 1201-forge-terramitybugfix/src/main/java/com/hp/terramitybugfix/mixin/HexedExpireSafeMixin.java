package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmEffectFixHelper;
import java.util.List;
import net.mcreator.terramity.entity.UnholyBeamEntity;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.HexedEffectExpiresProcedure;
import net.mcreator.terramity.procedures.StygianSafetyCheckProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复诅咒到期（HexedEffectExpiresProcedure）：
 * 1. 一次查找并缓存最近存活玩家，彻底根除 y+2.0 AABB 边缘竞态 NPE 崩服与 6 次重复全表排序；
 * 2. 排除创造、旁观者与刷新续期，避免误伤；
 * 3. 使用标准受击伤害结算半血惩罚，尊重无敌、图腾与伤害事件取消，不再暴力 setHealth 绕过保护。
 */
@Mixin(value = HexedEffectExpiresProcedure.class, remap = false)
public abstract class HexedExpireSafeMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeHexedExpire(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixPotionAndEffectExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide()) {
            return;
        }
        if (entity instanceof UnholyBeamEntity || !(entity instanceof LivingEntity lv) || !lv.isAlive() || lv.getHealth() <= 0.0F) {
            return;
        }
        // 刷新续期或非自然到期（如外部强制清除）不触发引爆
        if (lv.hasEffect(TerramityModMobEffects.HEXED.get())
                || !TmEffectFixHelper.isNaturallyExpiring(TerramityModMobEffects.HEXED.get())) {
            return;
        }

        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SMOKE, x, y + 0.72, z, 25, 0.0, 0.25, 0.0, 0.15);
            serverLevel.sendParticles(TerramityModParticleTypes.STYGIAN_PARTICLE.get(), x, y + 0.72, z, 35, 0.0, 0.25, 0.0, 0.15);
        }
        if (world instanceof Level level) {
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("terramity:hexed"));
            if (sound != null) {
                level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.PLAYERS, 2.0F, 1.0F);
            }
        }

        DamageSource magicDamage = new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC));
        if (!(entity instanceof Player)) {
            if (entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("terramity:hexsafe")))) {
                Player nearest = findNearestActivePlayer(world, x, y, z, 16.0);
                if (nearest != null) {
                    entity.teleportTo(nearest.getX(), nearest.getY(), nearest.getZ());
                }
            } else {
                entity.hurt(magicDamage, 20.0F);
            }
        } else {
            Player player = (Player) entity;
            if (!player.isCreative() && !player.isSpectator() && StygianSafetyCheckProcedure.execute(entity)) {
                float halfDamage = Math.max(0.5F, lv.getHealth() * 0.5F);
                lv.hurt(magicDamage, halfDamage);
            }
        }
    }

    private static Player findNearestActivePlayer(LevelAccessor world, double x, double y, double z, double halfSize) {
        List<Player> players = world.getEntitiesOfClass(
                Player.class,
                AABB.ofSize(new Vec3(x, y, z), halfSize * 2.0, halfSize * 2.0, halfSize * 2.0),
                p -> p.isAlive() && !p.isSpectator()
        );
        Player best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Player candidate : players) {
            double d = candidate.distanceToSqr(x, y, z);
            if (d < bestDistSq) {
                bestDistSq = d;
                best = candidate;
            }
        }
        return best;
    }
}
