package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.procedures.BombApplePlayerFinishesUsingItemProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 使炸弹苹果爆炸尊重 ALLOW_TERRAMITY_EXPLOSIVES 与 mobGriefing 游戏规则。
 */
@Mixin(value = BombApplePlayerFinishesUsingItemProcedure.class, remap = false)
public abstract class BombAppleExplosionFixMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;",
                    remap = true
            ),
            require = 0
    )
    private static Explosion terramitybugfix$respectRuleFire(Level level, Entity source, double x, double y, double z, float radius, boolean fire, Level.ExplosionInteraction interaction) {
        return level.explode(source, x, y, z, radius, fire, resolveInteraction(level, interaction));
    }

    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;",
                    remap = true
            )
    )
    private static Explosion terramitybugfix$respectRule(Level level, Entity source, double x, double y, double z, float radius, Level.ExplosionInteraction interaction) {
        return level.explode(source, x, y, z, radius, resolveInteraction(level, interaction));
    }

    private static Level.ExplosionInteraction resolveInteraction(Level level, Level.ExplosionInteraction original) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosiveProjectileNullOwner)
                && !TmBugfixHelpers.canTerramityExplosiveBreakBlocks(level)) {
            return Level.ExplosionInteraction.NONE;
        }
        return original;
    }
}
