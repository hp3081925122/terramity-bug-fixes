package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.ItemAnimationFactory;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.GeoItem;

/**
 * 优化 ItemAnimationFactory：
 * 原实现在 START/END 两个阶段每 tick 都无条件拷贝玩家主副手 ItemStack，且调用 getOrCreateTag() 产生空 NBT 污染。
 * 此处提前快速过滤非 START 阶段、非 GeoItem 及无有效 geckoAnim 标签的物品，消除绝大多数无意义分配与 NBT 污染。
 */
@Mixin(value = ItemAnimationFactory.class, remap = false)
public abstract class ItemAnimationFactoryMixin {
    @Unique
    private static boolean terramitybugfix$hasPendingGeoAnim(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof GeoItem)) {
            return false;
        }
        CompoundTag tag = stack.getTag();
        return tag != null && !tag.getString("geckoAnim").isEmpty();
    }

    @Inject(method = "animatedItems", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$fastSkipNonAnimItems(TickEvent.PlayerTickEvent event, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeGeoAnimationFactories)) {
            return;
        }
        if (event.phase != TickEvent.Phase.START || event.player == null) {
            ci.cancel();
            return;
        }
        if (!terramitybugfix$hasPendingGeoAnim(event.player.getMainHandItem())
                && !terramitybugfix$hasPendingGeoAnim(event.player.getOffhandItem())) {
            ci.cancel();
        }
    }
}
