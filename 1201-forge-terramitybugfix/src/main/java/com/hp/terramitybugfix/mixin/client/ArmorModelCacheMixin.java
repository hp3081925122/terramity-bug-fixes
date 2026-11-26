package com.hp.terramitybugfix.mixin.client;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmClientCache;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 缓存 Terramity 全部 14 套自定义盔甲（43 个部位扩展类）的 HumanoidModel 实例：
 * 消除每帧重复调用 EntityModelSet#bakeLayer 与新建 ModelPart/Map 的 CPU/GC 压力，
 * 并通过 TmClientCache 重载代数在 F3+T 资源重载后自动刷新缓存。
 */
@Mixin(targets = {
        "net.mcreator.terramity.item.BlueGnomeHatItem$Helmet$1",
        "net.mcreator.terramity.item.ConductiteArmorItem$Boots$1",
        "net.mcreator.terramity.item.ConductiteArmorItem$Chestplate$1",
        "net.mcreator.terramity.item.ConductiteArmorItem$Leggings$1",
        "net.mcreator.terramity.item.ConjurorItem$Boots$1",
        "net.mcreator.terramity.item.ConjurorItem$Chestplate$1",
        "net.mcreator.terramity.item.ConjurorItem$Helmet$1",
        "net.mcreator.terramity.item.ConjurorItem$Leggings$1",
        "net.mcreator.terramity.item.CosmiliteArmorItem$Boots$1",
        "net.mcreator.terramity.item.CosmiliteArmorItem$Chestplate$1",
        "net.mcreator.terramity.item.CosmiliteArmorItem$Helmet$1",
        "net.mcreator.terramity.item.CosmiliteArmorItem$Leggings$1",
        "net.mcreator.terramity.item.EvilKingArmorItem$Boots$1",
        "net.mcreator.terramity.item.EvilKingArmorItem$Chestplate$1",
        "net.mcreator.terramity.item.EvilKingArmorItem$Helmet$1",
        "net.mcreator.terramity.item.EvilKingArmorItem$Leggings$1",
        "net.mcreator.terramity.item.ExodiumWarlockItem$Boots$1",
        "net.mcreator.terramity.item.ExodiumWarlockItem$Chestplate$1",
        "net.mcreator.terramity.item.ExodiumWarlockItem$Helmet$1",
        "net.mcreator.terramity.item.ExodiumWarlockItem$Leggings$1",
        "net.mcreator.terramity.item.GobsGildedHatItem$Helmet$1",
        "net.mcreator.terramity.item.GundalfsHatItem$Helmet$1",
        "net.mcreator.terramity.item.HellspecItem$Boots$1",
        "net.mcreator.terramity.item.HellspecItem$Chestplate$1",
        "net.mcreator.terramity.item.HellspecItem$Helmet$1",
        "net.mcreator.terramity.item.HellspecItem$Leggings$1",
        "net.mcreator.terramity.item.NyxiumKnightItem$Boots$1",
        "net.mcreator.terramity.item.NyxiumKnightItem$Chestplate$1",
        "net.mcreator.terramity.item.NyxiumKnightItem$Helmet$1",
        "net.mcreator.terramity.item.NyxiumKnightItem$Leggings$1",
        "net.mcreator.terramity.item.RedGnomeHatItem$Helmet$1",
        "net.mcreator.terramity.item.ReveriumPaladinItem$Boots$1",
        "net.mcreator.terramity.item.ReveriumPaladinItem$Chestplate$1",
        "net.mcreator.terramity.item.ReveriumPaladinItem$Helmet$1",
        "net.mcreator.terramity.item.ReveriumPaladinItem$Leggings$1",
        "net.mcreator.terramity.item.VirentiumArmorItem$Boots$1",
        "net.mcreator.terramity.item.VirentiumArmorItem$Chestplate$1",
        "net.mcreator.terramity.item.VirentiumArmorItem$Helmet$1",
        "net.mcreator.terramity.item.VirentiumArmorItem$Leggings$1",
        "net.mcreator.terramity.item.VoidMageItem$Boots$1",
        "net.mcreator.terramity.item.VoidMageItem$Chestplate$1",
        "net.mcreator.terramity.item.VoidMageItem$Helmet$1",
        "net.mcreator.terramity.item.VoidMageItem$Leggings$1"
}, remap = false)
public abstract class ArmorModelCacheMixin {
    @Unique
    private HumanoidModel<?> terramitybugfix$cachedModel;

    @Unique
    private int terramitybugfix$cachedGen = -1;

    @Inject(method = "getHumanoidArmorModel", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$returnCachedArmorModel(
            LivingEntity living,
            ItemStack stack,
            EquipmentSlot slot,
            HumanoidModel<?> defaultModel,
            CallbackInfoReturnable<HumanoidModel<?>> cir
    ) {
        if (!TmBugfixConfig.getClient(TmBugfixConfig.CLIENT.cacheArmorModels)) {
            return;
        }
        HumanoidModel<?> cached = this.terramitybugfix$cachedModel;
        if (cached != null && this.terramitybugfix$cachedGen == TmClientCache.getModelReloadGen()) {
            if (living != null) {
                cached.crouching = living.isShiftKeyDown();
                cached.young = living.isBaby();
            }
            if (defaultModel != null) {
                cached.riding = defaultModel.riding;
            }
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = "getHumanoidArmorModel", at = @At("RETURN"))
    private void terramitybugfix$storeCachedArmorModel(
            LivingEntity living,
            ItemStack stack,
            EquipmentSlot slot,
            HumanoidModel<?> defaultModel,
            CallbackInfoReturnable<HumanoidModel<?>> cir
    ) {
        if (TmBugfixConfig.getClient(TmBugfixConfig.CLIENT.cacheArmorModels)) {
            HumanoidModel<?> result = cir.getReturnValue();
            if (result != null) {
                this.terramitybugfix$cachedModel = result;
                this.terramitybugfix$cachedGen = TmClientCache.getModelReloadGen();
            }
        }
    }
}
