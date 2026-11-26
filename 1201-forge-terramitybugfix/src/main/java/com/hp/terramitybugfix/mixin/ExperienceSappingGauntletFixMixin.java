package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.ExperienceSappingGauntletProcProcedure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 修复 ExperienceSappingGauntletProcProcedure：当生物经验掉落 <= 0 时不再生成 0 经验垃圾经验球实体。
 */
@Mixin(value = ExperienceSappingGauntletProcProcedure.class, remap = false)
public abstract class ExperienceSappingGauntletFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$skipZeroXpOrb(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity victim) || !(sourceentity instanceof LivingEntity attacker) || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (event instanceof LivingExperienceDropEvent dropEvent && dropEvent.isCanceled()) {
            return;
        }
        if (CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.EXPERIENCE_SAPPING_GAUNTLET.get(), attacker).isPresent()) {
            int xp = victim.getExperienceReward();
            if (xp > 0) {
                serverLevel.addFreshEntity(new ExperienceOrb(serverLevel, x, y, z, xp * 2));
            }
        }
    }
}
