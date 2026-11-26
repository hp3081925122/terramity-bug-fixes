package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmBugfixHelpers;
import net.mcreator.terramity.init.TerramityModEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.RegistryObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修正 Terramity 实体注册元数据：
 * 1. 将 18 个技能光束/环/炸弹/替身/黑洞等非怪物功能实体从 MobCategory.MONSTER 修正为 MobCategory.MISC，
 *    防止和平模式下技能实体被自动删除及占用主世界怪物刷怪上限；
 * 2. 通过 Forge 的 setTrackingRange(int) 覆写原模组以方块单位误填的 32/48/50/64/96/128 区块追踪范围
 *    （Boss 收敛为 10 区块，其余实体收敛为 8 区块），消除跨数十区块的无效实体同步开销。
 */
@Mixin(value = TerramityModEntities.class, remap = false)
public abstract class TerramityEntitiesMixin {
    @Inject(method = "register", at = @At("HEAD"))
    private static <T extends Entity> void terramitybugfix$fixEntityBuilder(
            String registryname,
            EntityType.Builder<T> entityTypeBuilder,
            CallbackInfoReturnable<RegistryObject<EntityType<T>>> cir
    ) {
        if (entityTypeBuilder == null || registryname == null) {
            return;
        }
        EntityTypeBuilderAccessor accessor = (EntityTypeBuilderAccessor) entityTypeBuilder;
        if (TmBugfixHelpers.NON_MONSTER_UTILITY_ENTITY_IDS.contains(registryname)
                && accessor.terramitybugfix$getCategory() == MobCategory.MONSTER) {
            accessor.terramitybugfix$setCategory(MobCategory.MISC);
        }
        int clamped = TmBugfixHelpers.BOSS_ENTITY_IDS.contains(registryname) ? 10 : 8;
        entityTypeBuilder.setTrackingRange(clamped);
        accessor.terramitybugfix$setClientTrackingRange(clamped);
    }
}
