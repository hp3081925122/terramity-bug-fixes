package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.entity.FinalKamehamehaEntity;
import net.mcreator.terramity.entity.GalickGunEntity;
import net.mcreator.terramity.entity.SnifferKamehamehaEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 修复三种光束实体因拼写错误（setDeltaMovemen 漏了 t）未真正覆写 Entity#setDeltaMovement 的问题，确保光束保持静止不被击退位移。
 */
@Mixin(value = {
        FinalKamehamehaEntity.class,
        GalickGunEntity.class,
        SnifferKamehamehaEntity.class
})
public abstract class BeamEntityMotionFixMixin extends PathfinderMob {
    protected BeamEntityMotionFixMixin(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public void setDeltaMovement(Vec3 motion) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixExplosionsAndBossPerformance)) {
            return;
        }
        super.setDeltaMovement(motion);
    }
}
