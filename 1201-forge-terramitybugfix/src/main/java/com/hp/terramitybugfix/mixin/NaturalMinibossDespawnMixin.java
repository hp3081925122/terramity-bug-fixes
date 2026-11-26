package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.entity.DuskrokEntity;
import net.mcreator.terramity.entity.HellrokEntity;
import net.mcreator.terramity.entity.MegabiteEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复自然生成的普通精英怪（Duskrok、Hellrok、Megabite）默认永久不消失的问题：
 * 原模组在构造器中硬编码调用 setPersistenceRequired() 且 removeWhenFarAway 恒返回 false，
 * 长期探索后会将主世界/下界敌对怪物刷新池彻底占满导致其他怪物停刷。
 * 修复后它们可按原版机制在远离玩家后正常消失，被命名牌命名或拴绳后依然持久保留。
 */
@Mixin({DuskrokEntity.class, HellrokEntity.class, MegabiteEntity.class})
public abstract class NaturalMinibossDespawnMixin {
    @Redirect(
            method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/monster/Monster;setPersistenceRequired()V"
            ),
            require = 0
    )
    private void terramitybugfix$skipForcedPersistenceOnSuper(net.minecraft.world.entity.monster.Monster self) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.allowNaturalMinibossesDespawn)) {
            self.setPersistenceRequired();
        }
    }

    @Redirect(
            method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/mcreator/terramity/entity/DuskrokEntity;setPersistenceRequired()V"
            ),
            require = 0
    )
    private void terramitybugfix$skipDuskrokPersistence(DuskrokEntity self) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.allowNaturalMinibossesDespawn)) {
            self.setPersistenceRequired();
        }
    }

    @Redirect(
            method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/mcreator/terramity/entity/HellrokEntity;setPersistenceRequired()V"
            ),
            require = 0
    )
    private void terramitybugfix$skipHellrokPersistence(HellrokEntity self) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.allowNaturalMinibossesDespawn)) {
            self.setPersistenceRequired();
        }
    }

    @Redirect(
            method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/mcreator/terramity/entity/MegabiteEntity;setPersistenceRequired()V"
            ),
            require = 0
    )
    private void terramitybugfix$skipMegabitePersistence(MegabiteEntity self) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.allowNaturalMinibossesDespawn)) {
            self.setPersistenceRequired();
        }
    }

    @Inject(method = "removeWhenFarAway", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$allowDespawnWhenFarAway(double distanceToClosestPlayer, CallbackInfoReturnable<Boolean> cir) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.allowNaturalMinibossesDespawn)) {
            cir.setReturnValue(true);
        }
    }
}
