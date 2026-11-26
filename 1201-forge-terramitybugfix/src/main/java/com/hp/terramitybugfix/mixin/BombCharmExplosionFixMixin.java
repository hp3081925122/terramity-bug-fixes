package com.hp.terramitybugfix.mixin;

import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.BombCharmExplosionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 根治 BombCharmExplosionProcedure 双人佩戴互相引爆导致的无限递归 StackOverflowError 崩服漏洞：
 * 增加线程级重入锁、服务端校验与存活 LivingEntity 过滤（避免同时炸毁掉落物/盔甲架等非生物实体）。
 */
@Mixin(value = BombCharmExplosionProcedure.class, remap = false)
public abstract class BombCharmExplosionFixMixin {
    @Unique
    private static final ThreadLocal<Boolean> TERRAMITYBUGFIX$IN_BOMB_CHARM = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$guardBombCharmRecursion(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        ci.cancel();
        if (entity == null || world == null || world.isClientSide()) {
            return;
        }
        if (Boolean.TRUE.equals(TERRAMITYBUGFIX$IN_BOMB_CHARM.get())) {
            return;
        }
        if (entity instanceof LivingEntity lv
                && CuriosApi.getCuriosHelper().findEquippedCurio(TerramityModItems.BOMB_CHARM.get(), lv).isPresent()) {
            TERRAMITYBUGFIX$IN_BOMB_CHARM.set(Boolean.TRUE);
            try {
                Vec3 center = new Vec3(x, y, z);
                DamageSource source = new DamageSource(
                        world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.EXPLOSION),
                        entity
                );
                for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(2.0))) {
                    if (target != entity && target.isAlive()) {
                        target.hurt(source, 5.0F);
                    }
                }
                if (world instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 30, 2.0, 2.0, 2.0, 0.0);
                }
                if (world instanceof Level level) {
                    SoundEvent explodeSound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("minecraft", "entity.generic.explode"));
                    if (explodeSound != null) {
                        level.playSound(null, BlockPos.containing(x, y, z), explodeSound, SoundSource.NEUTRAL, 3.0F, 1.0F);
                    }
                }
            } finally {
                TERRAMITYBUGFIX$IN_BOMB_CHARM.set(Boolean.FALSE);
            }
        }
    }
}
