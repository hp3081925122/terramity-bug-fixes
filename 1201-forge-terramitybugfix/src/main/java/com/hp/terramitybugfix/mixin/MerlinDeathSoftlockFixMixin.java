package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.List;
import net.mcreator.terramity.entity.EnchanterMerlinEntity;
import net.mcreator.terramity.entity.SorceressCirceEntity;
import net.mcreator.terramity.procedures.MerlinDeathProcProcedure;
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
 * 修复 MerlinDeathProcProcedure 永久无敌软锁：
 * 放行 /kill 与虚空伤害，且在 96 格内已无搭档 SorceressCirceEntity 时允许正常死亡。
 */
@Mixin(value = MerlinDeathProcProcedure.class, remap = false)
public abstract class MerlinDeathSoftlockFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$preventMerlinSoftlock(Event event, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        if (!(entity instanceof EnchanterMerlinEntity merlin)) {
            return;
        }
        if (event instanceof LivingDeathEvent lde && lde.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            ci.cancel();
            return;
        }
        List<SorceressCirceEntity> partners = merlin.level().getEntitiesOfClass(
                SorceressCirceEntity.class,
                new AABB(merlin.position(), merlin.position()).inflate(96.0),
                Entity::isAlive
        );
        if (partners.isEmpty()) {
            ci.cancel();
        }
    }
}
