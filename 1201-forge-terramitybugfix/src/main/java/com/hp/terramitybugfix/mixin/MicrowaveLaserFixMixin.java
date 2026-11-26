package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import java.util.HashSet;
import java.util.Set;
import net.mcreator.terramity.init.TerramityModEnchantments;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.LargeMuzzleSmokeCloudProcedure;
import net.mcreator.terramity.procedures.MicrowaveLaserProcedure;
import net.mcreator.terramity.procedures.PushbackProcedure;
import net.mcreator.terramity.procedures.SharperRoundsDamageProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化 MicrowaveLaserProcedure：将 450 次重复射线裁剪合并为单次射线并去重命中活体，同时在光束终点释放原版末地烛爆发粒子。
 */
@Mixin(value = MicrowaveLaserProcedure.class, remap = false)
public abstract class MicrowaveLaserFixMixin {
    private static final ResourceLocation MICROWAVE_SOUND = new ResourceLocation("terramity", "microwave_fire");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$singleClipMicrowave(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null) {
            return;
        }
        double bulletDamage = EnchantmentHelper.getItemEnchantmentLevel(TerramityModEnchantments.SHARPER_ROUNDS.get(), itemstack) != 0
                ? 15.0 * SharperRoundsDamageProcedure.execute(world, itemstack)
                : 15.0;

        PushbackProcedure.execute(world, entity, itemstack);
        TmWave3Helper.playSoundServer(world, x, y, z, MICROWAVE_SOUND, SoundSource.PLAYERS, 4.0F, 1.0F);
        LargeMuzzleSmokeCloudProcedure.execute(world, entity.getX(), entity.getY(), entity.getZ());

        if (!(world instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 start = entity.getEyePosition(1.0F);
        Vec3 look = entity.getViewVector(1.0F);
        Vec3 maxEnd = start.add(look.scale(50.0));
        HitResult blockHit = serverLevel.clip(new ClipContext(start, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        double maxDist = blockHit.getType() == HitResult.Type.MISS ? 50.0 : start.distanceTo(blockHit.getLocation());

        DamageSource ds = new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.ON_FIRE), entity);
        RandomSource rand = RandomSource.create();
        Set<Integer> hitIds = new HashSet<>();
        int steps = Math.max(1, (int) Math.ceil(maxDist));
        Vec3 endPos = start;
        for (int i = 1; i <= steps; i++) {
            double d = Math.min(i, maxDist);
            Vec3 p = start.add(look.scale(d));
            endPos = p;
            serverLevel.sendParticles(TerramityModParticleTypes.LASER.get(), p.x, p.y, p.z, Mth.nextInt(rand, 4, 6), 0.0, 0.0, 0.0, 0.01);
            for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(0.75))) {
                if (target != entity && target.isAlive() && hitIds.add(target.getId())) {
                    target.setSecondsOnFire(2);
                    target.hurt(ds, (float) bulletDamage);
                }
            }
        }
        serverLevel.sendParticles(ParticleTypes.END_ROD, endPos.x, endPos.y, endPos.z, 50, 0.0, 0.0, 0.0, 0.02);
    }
}
