package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.ArmorAnimationFactory;
import net.mcreator.terramity.item.ConductiteScouterItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 ArmorAnimationFactory 跨模组动画冲突与 NBT 污染：
 * 原实现会对任意模组的 GeoItem 盔甲调用 getOrCreateTag() 并将 geckoAnim 清空，导致其他模组盔甲动画失效。
 * 此处仅处理 Terramity 自身的 ConductiteScouterItem，且只读检查已有标签。
 */
@Mixin(value = ArmorAnimationFactory.class, remap = false)
public abstract class ArmorAnimationFactoryMixin {
    @Unique
    private static final EquipmentSlot[] TERRAMITYBUGFIX$ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    @Inject(method = "animatedArmors", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$onlyHandleOwnArmor(TickEvent.PlayerTickEvent event, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.optimizeGeoAnimationFactories)) {
            return;
        }
        ci.cancel();
        if (event.phase != TickEvent.Phase.END || event.player == null) {
            return;
        }
        Player player = event.player;
        for (EquipmentSlot slot : TERRAMITYBUGFIX$ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ConductiteScouterItem scouter)) {
                continue;
            }
            CompoundTag tag = stack.getTag();
            if (tag == null) {
                continue;
            }
            String animation = tag.getString("geckoAnim");
            if (!animation.isEmpty()) {
                tag.putString("geckoAnim", "");
                if (player.level().isClientSide()) {
                    scouter.animationprocedure = animation;
                }
            }
        }
    }
}
