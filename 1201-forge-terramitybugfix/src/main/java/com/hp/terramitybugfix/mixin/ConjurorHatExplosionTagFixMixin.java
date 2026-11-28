package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.ConjurorHatReductionProcedure;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复魔术师礼帽减伤过程（ConjurorHatReductionProcedure）仅判断 DamageTypes.EXPLOSION、
 * 漏判 DamageTypes.PLAYER_EXPLOSION 的问题（MCR-60）：
 * 改为使用 DamageTypeTags.IS_EXPLOSION，使 20% 爆炸减伤对苦力怕、点燃 TNT 与玩家归属爆炸同步生效。
 */
@Mixin(value = ConjurorHatReductionProcedure.class, remap = false)
public abstract class ConjurorHatExplosionTagFixMixin {
    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;D)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/resources/ResourceKey;)Z",
                    remap = true
            )
    )
    private static boolean terramitybugfix$matchExplosionTagInConjurorHat(DamageSource source, ResourceKey<DamageType> key) {
        if (key == DamageTypes.EXPLOSION
                && TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return source.is(DamageTypeTags.IS_EXPLOSION);
        }
        return source.is(key);
    }
}
