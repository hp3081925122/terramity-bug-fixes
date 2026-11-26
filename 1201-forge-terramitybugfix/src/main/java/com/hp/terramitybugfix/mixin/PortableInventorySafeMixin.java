package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import javax.annotation.Nullable;
import net.mcreator.terramity.item.AmmoBagItem;
import net.mcreator.terramity.item.BloodContractItem;
import net.mcreator.terramity.item.OcarinaOfPowerItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复弹药袋、血契、力量陶笛的 readShareTag 必现 NPE 崩端漏洞：
 * 仅当共享 NBT 包含合法的 "Inventory" 复合标签（TAG_COMPOUND）时才执行反序列化，
 * 避免铁砧改名、附魔或写入 songID 后同步到客户端直接抛出 NullPointerException。
 */
@Mixin(value = {
        AmmoBagItem.class,
        BloodContractItem.class,
        OcarinaOfPowerItem.class
}, remap = false)
public abstract class PortableInventorySafeMixin extends Item {
    protected PortableInventorySafeMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "readShareTag", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$safeReadShareTag(ItemStack stack, @Nullable CompoundTag nbt, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            return;
        }
        ci.cancel();
        super.readShareTag(stack, nbt);
        if (nbt != null && nbt.contains("Inventory", Tag.TAG_COMPOUND)) {
            CompoundTag invTag = nbt.getCompound("Inventory");
            stack.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(capability -> {
                if (capability instanceof ItemStackHandler handler) {
                    handler.deserializeNBT(invTag);
                }
            });
        }
    }
}
