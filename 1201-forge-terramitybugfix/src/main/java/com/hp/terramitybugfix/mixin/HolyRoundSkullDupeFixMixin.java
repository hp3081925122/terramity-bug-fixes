package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.HolyRoundProjectileProjectileHitsLivingEntityProcedure;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 HolyRoundProjectileProjectileHitsLivingEntityProcedure 无限刷凋灵骷髅头颅漏洞：
 * 原代码只要圣光弹命中凋灵骷髅就无条件掉落 1 个头颅（无需击杀，甚至给凋灵骷髅抗性/回血即可无限刷头）。
 * 改为仅在本次命中使凋灵骷髅致死（且每只最多触发一次、尊重 doMobLoot）时掉落头颅。
 */
@Mixin(value = HolyRoundProjectileProjectileHitsLivingEntityProcedure.class, remap = false)
public abstract class HolyRoundSkullDupeFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$onlyDropSkullOnKill(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide()) {
            return;
        }
        entity.invulnerableTime = 0;
        if (entity instanceof LivingEntity lv && lv.getMobType() == MobType.UNDEAD) {
            lv.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC)), 10.0F);
            lv.setSecondsOnFire(6);
            lv.invulnerableTime = 0;
            if (lv instanceof WitherSkeleton skeleton
                    && (skeleton.getHealth() <= 0.0F || !skeleton.isAlive())
                    && !skeleton.getPersistentData().getBoolean("tm_holy_skull_dropped")
                    && world instanceof ServerLevel serverLevel
                    && serverLevel.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
                skeleton.getPersistentData().putBoolean("tm_holy_skull_dropped", true);
                ItemEntity drop = new ItemEntity(serverLevel, x, y, z, new ItemStack(Blocks.WITHER_SKELETON_SKULL));
                drop.setPickUpDelay(10);
                serverLevel.addFreshEntity(drop);
            }
        }
    }
}
