package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave2Helper;
import java.util.Comparator;
import net.mcreator.terramity.entity.UnholyBeamEntity;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.init.TerramityModMobEffects;
import net.mcreator.terramity.procedures.StygianBloodMobplayerCollidesBlockProcedure;
import net.mcreator.terramity.procedures.StygianSafetyCheckProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复冥河之血实体碰撞过程的两项高危缺陷：
 * 1. hexsafe 实体传送时因 Y+2.0 AABB 偏移导致 findFirst().orElse(null) 必现空指针崩溃；
 * 2. 掉落物横跨多格液体边界时单 tick 触发 2~4 次转化造成黑物质/乐谱/月石刷物漏洞，且合并为单堆生成减少实体数量。
 */
@Mixin(value = StygianBloodMobplayerCollidesBlockProcedure.class, remap = false)
public abstract class StygianBloodCollisionFixMixin {
    private static final ResourceKey<DamageType> BLOOD_BOILING =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("terramity", "blood_boiling"));
    private static final TagKey<EntityType<?>> HEXSAFE_TAG =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("terramity", "hexsafe"));
    private static final ResourceLocation HEXED_SOUND = new ResourceLocation("terramity", "hexed");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeCollide(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (entity == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        // 处理生物碰撞：施加 HEXED + 沸血伤害，或将 hexsafe 生物安全传送至最近存活非旁观玩家
        if (!(entity instanceof Player p && (p.getAbilities().instabuild || p.isSpectator()))
                && !(entity instanceof UnholyBeamEntity)
                && !(entity instanceof LivingEntity living && living.hasEffect(TerramityModMobEffects.HEXED.get()))) {
            if (entity instanceof LivingEntity living && StygianSafetyCheckProcedure.execute(entity)) {
                living.addEffect(new MobEffectInstance(TerramityModMobEffects.HEXED.get(), 10, 0));
                living.hurt(
                        new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BLOOD_BOILING)),
                        2.0F
                );
            } else if (!(entity instanceof Player) && entity.getType().is(HEXSAFE_TAG)) {
                Vec3 center = new Vec3(x, y, z);
                Player nearest = serverLevel.getEntitiesOfClass(
                                Player.class,
                                AABB.ofSize(center, 32.0, 32.0, 32.0),
                                pl -> pl.isAlive() && !pl.isSpectator()
                        )
                        .stream()
                        .min(Comparator.comparingDouble(pl -> pl.distanceToSqr(x, y, z)))
                        .orElse(null);
                if (nearest != null) {
                    playHexedSound(serverLevel, x, y, z);
                    entity.teleportTo(nearest.getX(), nearest.getY(), nearest.getZ());
                    if (entity instanceof ServerPlayer sp) {
                        sp.connection.teleport(nearest.getX(), nearest.getY(), nearest.getZ(), sp.getYRot(), sp.getXRot());
                    }
                }
            }
        }

        // 处理物品实体转化：服务端幂等去重，防止跨格重复转化刷物
        if (entity instanceof ItemEntity itemEntity) {
            if (itemEntity.isRemoved() || !itemEntity.isAlive()) {
                return;
            }
            ItemStack stack = itemEntity.getItem();
            if (stack.isEmpty()) {
                return;
            }
            if (stack.isEnchantable() && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.VANISHING_CURSE, stack) == 0) {
                stack.enchant(Enchantments.VANISHING_CURSE, 1);
                return;
            }

            Item resultItem = null;
            if (stack.is(TerramityModItems.BLACK_MATTER.get())) {
                resultItem = TerramityModItems.EMPTY_ESSENCE.get();
            } else if (stack.is(TerramityModItems.MUSIC_SHEET_OF_LIFE.get())) {
                resultItem = TerramityModItems.MUSIC_SHEET_OF_DESTRUCTION.get();
            } else if (stack.is(Blocks.DEEPSLATE.asItem())) {
                resultItem = TerramityModItems.MOONSTONE_ROCK.get();
            }

            if (resultItem != null) {
                int count = stack.getCount();
                // 立即清零并移除原物品实体，确保同一 tick 内相邻液体格回调直接跳过
                stack.setCount(0);
                itemEntity.discard();
                TmWave2Helper.spawnMergedItemStack(serverLevel, x + 0.5, y + 0.5, z + 0.5, new ItemStack(resultItem), count, 10);
                playHexedSound(serverLevel, x, y, z);
            }
        }
    }

    private static void playHexedSound(ServerLevel level, double x, double y, double z) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(HEXED_SOUND);
        if (sound != null) {
            level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.NEUTRAL, 2.0F, (float) Mth.nextDouble(level.random, 0.9, 1.1));
        }
    }
}
