package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import java.util.List;
import net.mcreator.terramity.configuration.TerramityBossHealthConfigConfiguration;
import net.mcreator.terramity.procedures.MultiplayerBossScalingProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MultiplayerBossScalingProcedure 三处缺陷：
 * 1. 隔离 Minecraft.getInstance() 客户端类引用并排除旁观与创造模式玩家；
 * 2. 修正多算首个玩家的血量倍率公式（改为 1.0 + (playerCount - 1) * 0.667，2 人为 1.667 倍而非错误的 2.334 倍）；
 * 3. 增加 tm_boss_scaled 幂等标记防止反复叠乘最大生命值。
 */
@Mixin(value = MultiplayerBossScalingProcedure.class, remap = false)
public abstract class MultiplayerBossScalingFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeBossScaling(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity boss) || world == null || world.isClientSide()) {
            return;
        }
        if (!Boolean.TRUE.equals(TerramityBossHealthConfigConfiguration.MULTIPLAYERBOSSHEALTHSCALING.get())) {
            return;
        }
        if (boss.getPersistentData().getBoolean("tm_boss_scaled")) {
            return;
        }
        boss.getPersistentData().putBoolean("tm_boss_scaled", true);
        Vec3 center = new Vec3(x, y, z);
        List<Player> players = world.getEntitiesOfClass(
                Player.class,
                new AABB(center, center).inflate(32.0),
                p -> p.isAlive() && !TmBugfixHelpers.isSpectatorSafe(p) && !TmBugfixHelpers.isCreativeSafe(p)
        );
        int extraPlayers = Math.max(0, players.size() - 1);
        if (extraPlayers > 0) {
            AttributeInstance maxHp = boss.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) {
                double scale = 1.0 + extraPlayers * 0.667;
                maxHp.setBaseValue(maxHp.getBaseValue() * scale);
                boss.setHealth(boss.getMaxHealth());
            }
        }
    }
}
