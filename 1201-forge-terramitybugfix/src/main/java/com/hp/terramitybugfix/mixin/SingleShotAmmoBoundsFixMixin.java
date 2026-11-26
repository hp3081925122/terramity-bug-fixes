package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.procedures.BlasphemicRaptureRightclickedProcedure;
import net.mcreator.terramity.procedures.FlareGunRightclickedProcedure;
import net.mcreator.terramity.procedures.MeteorGunRightclickedProcedure;
import net.mcreator.terramity.procedures.RocketLauncherRightclickedProcedure;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复单发重型武器（火箭筒、亵渎狂喜、信号枪、陨石炮）在 ammoLoaded 越界（<0 或 >1）时因 == 0.0 / == 1.0 严格判等导致永久卡弹的问题。
 */
@Mixin(value = {
        RocketLauncherRightclickedProcedure.class,
        BlasphemicRaptureRightclickedProcedure.class,
        FlareGunRightclickedProcedure.class,
        MeteorGunRightclickedProcedure.class
}, remap = false)
public abstract class SingleShotAmmoBoundsFixMixin {
    @Inject(method = "execute", at = @At("HEAD"))
    private static void terramitybugfix$clampSingleShotAmmo(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        if (itemstack == null || itemstack.isEmpty()) {
            return;
        }
        CompoundTag tag = itemstack.getTag();
        if (tag != null && tag.contains("ammoLoaded")) {
            double loaded = tag.getDouble("ammoLoaded");
            if (loaded < 0.0) {
                tag.putDouble("ammoLoaded", 0.0);
            } else if (loaded > 1.0) {
                tag.putDouble("ammoLoaded", 1.0);
            }
        }
    }
}
