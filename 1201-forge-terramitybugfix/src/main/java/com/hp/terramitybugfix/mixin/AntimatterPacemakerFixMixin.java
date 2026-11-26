package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.Optional;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModEntities;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.AntimatterPacemakerDeathProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/**
 * 修复 AntimatterPacemakerDeathProcedure：
 * 忽略已取消（已被复活饰品救活）与 /kill/虚空死亡事件，且仅损坏一枚起搏器并在服务端执行。
 */
@Mixin(value = AntimatterPacemakerDeathProcedure.class, remap = false)
public abstract class AntimatterPacemakerFixMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$safePacemakerDeath(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity lv) || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (event instanceof LivingDeathEvent lde) {
            if (lde.isCanceled() || lde.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
        }
        if (CuriosApi.getCuriosHelper().findFirstCurio(lv, TerramityModItems.ANTIMATTER_PACEMAKER.get()).isEmpty()) {
            return;
        }
        TerramityMod.queueServerWork(1, () -> {
            if (lv.getHealth() <= 0.0F || !lv.isAlive()) {
                Entity bomb = TerramityModEntities.ANTIMATTER_BOMB_ENTITY.get().spawn(serverLevel, BlockPos.containing(x, y, z), MobSpawnType.MOB_SUMMONED);
                if (bomb != null) {
                    bomb.setDeltaMovement(0.0, 0.0, 0.0);
                }
                Optional<SlotResult> curio = CuriosApi.getCuriosHelper().findFirstCurio(lv, TerramityModItems.ANTIMATTER_PACEMAKER.get());
                if (curio.isPresent()) {
                    ItemStack stack = curio.get().stack();
                    if (stack.hurt(1, RandomSource.create(), null)) {
                        stack.shrink(1);
                        stack.setDamageValue(0);
                    }
                }
            }
        });
    }
}
