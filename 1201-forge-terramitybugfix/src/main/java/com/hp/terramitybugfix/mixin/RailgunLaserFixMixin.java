package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import java.util.HashSet;
import java.util.Set;
import net.mcreator.terramity.init.TerramityModEnchantments;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.init.TerramityModParticleTypes;
import net.mcreator.terramity.procedures.IntensePushbackProcedure;
import net.mcreator.terramity.procedures.LargeMuzzleSmokeCloudProcedure;
import net.mcreator.terramity.procedures.RailgunLaserProcedure;
import net.mcreator.terramity.procedures.SharperRoundsDamageProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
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
 * 优化 RailgunLaserProcedure：
 * 将单发高达 3000 次方块射线检测（250 步 × 12 次 ClipContext）压缩为 1 次方块阻挡射线 + 沿光束步进至墙面即止，并对命中活体去重。
 */
@Mixin(value = RailgunLaserProcedure.class, remap = false)
public abstract class RailgunLaserFixMixin {
    private static final ResourceLocation RAILGUN_SOUND = new ResourceLocation("terramity", "railgun_fire_second");
    private static final ResourceLocation SHOCK_DAMAGE = new ResourceLocation("terramity", "electric_shock");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$singleClipRailgun(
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
                ? 40.0 * SharperRoundsDamageProcedure.execute(world, itemstack)
                : 40.0;

        IntensePushbackProcedure.execute(world, entity, itemstack);
        TmWave3Helper.playSoundServer(world, x, y, z, RAILGUN_SOUND, SoundSource.PLAYERS, 4.0F, 1.0F);
        LargeMuzzleSmokeCloudProcedure.execute(world, entity.getX(), entity.getY(), entity.getZ());

        if (!(world instanceof ServerLevel serverLevel)) {
            return;
        }
        serverLevel.sendParticles(TerramityModParticleTypes.ELECTRIC_SHOCK_PARTICLE.get(), entity.getX(), entity.getY() + 1.3, entity.getZ(), 35, 0.0, 0.0, 0.0, 0.225);

        Vec3 start = entity.getEyePosition(1.0F);
        Vec3 look = entity.getViewVector(1.0F);
        Vec3 maxEnd = start.add(look.scale(250.0));
        HitResult blockHit = serverLevel.clip(new ClipContext(start, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        double maxDist = blockHit.getType() == HitResult.Type.MISS ? 250.0 : start.distanceTo(blockHit.getLocation());

        DamageSource ds = new DamageSource(
                serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, SHOCK_DAMAGE)),
                entity
        );
        RandomSource rand = RandomSource.create();
        Set<Integer> hitIds = new HashSet<>();
        int steps = Math.max(1, (int) Math.ceil(maxDist));
        for (int i = 1; i <= steps; i++) {
            double d = Math.min(i, maxDist);
            Vec3 p = start.add(look.scale(d));
            serverLevel.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, Mth.nextInt(rand, 2, 4), 0.0, 0.0, 0.0, 0.01);
            serverLevel.sendParticles(TerramityModParticleTypes.ELECTRIC_SHOCK_PARTICLE.get(), p.x, p.y, p.z, Mth.nextInt(rand, 2, 4), 0.0, 0.0, 0.0, 0.01);
            for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(0.75))) {
                if (target != entity && target.isAlive() && hitIds.add(target.getId())) {
                    target.hurt(ds, (float) bulletDamage);
                    target.addEffect(new MobEffectInstance(TerramityModMobEffects.ELECTRIC_SHOCK_EFFECT.get(), 60, 0));
                }
            }
        }
    }
}
