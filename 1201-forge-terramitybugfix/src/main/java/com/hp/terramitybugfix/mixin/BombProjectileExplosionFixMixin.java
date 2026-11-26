package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.BombProjectileHitsBlockProcedure;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复投掷炸弹命中方块（BombProjectileHitsBlockProcedure）：
 * 1. 伤害过滤为 LivingEntity，避免先摧毁地面掉落物；
 * 2. 尊重 ALLOW_TERRAMITY_EXPLOSIVES 与 mobGriefing 游戏规则。
 */
@Mixin(value = BombProjectileHitsBlockProcedure.class, remap = false)
public abstract class BombProjectileExplosionFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeBombExplosion(LevelAccessor world, double x, double y, double z, Entity immediatesourceentity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosiveProjectileNullOwner)) {
            return;
        }
        ci.cancel();
        if (immediatesourceentity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        immediatesourceentity.discard();

        Vec3 center = new Vec3(x, y, z);
        DamageSource source = new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.PLAYER_EXPLOSION));
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(2.0), LivingEntity::isAlive)) {
            target.hurt(source, 7.0F);
        }

        Level.ExplosionInteraction mode = TmBugfixHelpers.canTerramityExplosiveBreakBlocks(serverLevel)
                ? Level.ExplosionInteraction.TNT
                : Level.ExplosionInteraction.NONE;
        serverLevel.explode(null, x, y, z, 4.0F, mode);

        serverLevel.sendParticles(TerramityModParticleTypes.BOMB_SMOKE.get(), x, y + Mth.nextDouble(serverLevel.random, -3.0, 3.0), z, 50, 1.0, 1.0, 1.0, Mth.nextDouble(serverLevel.random, 0.15, 0.25));
        serverLevel.sendParticles(TerramityModParticleTypes.BOMB_SMOKE_DARK.get(), x, y + Mth.nextDouble(serverLevel.random, -3.0, 3.0), z, 50, 1.0, 1.0, 1.0, Mth.nextDouble(serverLevel.random, 0.15, 0.25));
    }
}
