package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import java.util.List;
import net.mcreator.terramity.procedures.SetPosTrialGuardianProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 SetPosTrialGuardianProcedure 瞬移锁定任意非守卫实体（如掉落物、箭矢、盔甲架）的问题：
 * 改为锁定 32 格内最近的存活非创造、非旁观玩家。
 */
@Mixin(value = SetPosTrialGuardianProcedure.class, remap = false)
public abstract class SetPosTrialGuardianFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$targetClosestCombatPlayer(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide()) {
            return;
        }
        Vec3 center = new Vec3(x, y, z);
        List<Player> players = world.getEntitiesOfClass(
                Player.class,
                new AABB(center, center).inflate(32.0),
                p -> p.isAlive() && !TmBugfixHelpers.isCreativeSafe(p) && !TmBugfixHelpers.isSpectatorSafe(p)
        );
        Player closest = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Player p : players) {
            double dsq = p.distanceToSqr(center);
            if (dsq < bestDistSq) {
                bestDistSq = dsq;
                closest = p;
            }
        }
        if (closest != null) {
            entity.teleportTo(closest.getX(), closest.getY() + 6.0, closest.getZ());
        }
    }
}
