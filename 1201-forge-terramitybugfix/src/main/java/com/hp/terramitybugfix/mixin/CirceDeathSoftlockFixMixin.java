package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.List;
import net.mcreator.terramity.entity.EnchanterMerlinEntity;
import net.mcreator.terramity.entity.SorceressCirceEntity;
import net.mcreator.terramity.procedures.CirceDeathProcProcedure;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 CirceDeathProcProcedure 永久无敌软锁：
 * 1. 放行 /kill 与虚空伤害（BYPASSES_INVULNERABILITY）；
 * 2. 若 96 格内已不存在搭档 EnchanterMerlinEntity（例如单独召唤或搭档已坠虚空/脱战），则直接允许正常死亡，不再永久卡死在 1 血无敌状态。
 */
@Mixin(value = CirceDeathProcProcedure.class, remap = false)
public abstract class CirceDeathSoftlockFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$preventCirceSoftlock(Event event, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        if (!(entity instanceof SorceressCirceEntity circe)) {
            return;
        }
        if (event instanceof LivingDeathEvent lde && lde.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            ci.cancel();
            return;
        }
        List<EnchanterMerlinEntity> partners = circe.level().getEntitiesOfClass(
                EnchanterMerlinEntity.class,
                new AABB(circe.position(), circe.position()).inflate(96.0),
                Entity::isAlive
        );
        if (partners.isEmpty()) {
            ci.cancel();
        }
    }
}
