package com.hp.terramitybugfix.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 访问器：允许在实体注册阶段修正错误归类为 MONSTER 的非怪物特效/炸弹实体分类与异常过大的追踪半径。
 */
@Mixin(EntityType.Builder.class)
public interface EntityTypeBuilderAccessor {
    @Accessor("category")
    MobCategory terramitybugfix$getCategory();

    @Mutable
    @Accessor("category")
    void terramitybugfix$setCategory(MobCategory category);

    @Accessor("clientTrackingRange")
    int terramitybugfix$getClientTrackingRange();

    @Accessor("clientTrackingRange")
    void terramitybugfix$setClientTrackingRange(int range);
}
