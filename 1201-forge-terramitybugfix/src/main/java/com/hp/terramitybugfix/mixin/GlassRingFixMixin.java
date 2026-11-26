package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import java.util.Optional;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.procedures.GlassRingFunctionProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/**
 * 修复 GlassRingFunctionProcedure 复活缺陷：
 * 1. 尊重 /kill 与虚空伤害及已取消的死亡事件；
 * 2. 仅损坏佩戴的第一枚玻璃戒指而非用 forEach 一次性震碎全部同类戒指；
 * 3. 仅在服务端结算，消除客户端误耗耐久导致不同步。
 */
@Mixin(value = GlassRingFunctionProcedure.class, remap = false)
public abstract class GlassRingFixMixin {
    private static final ResourceLocation GLASS_BREAK = new ResourceLocation("minecraft", "block.glass.break");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void terramitybugfix$safeGlassRingRevive(
            Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity lv) || world == null || world.isClientSide()) {
            return;
        }
        if (event instanceof LivingDeathEvent lde) {
            if (lde.isCanceled() || lde.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
        }
        Optional<SlotResult> found = CuriosApi.getCuriosHelper().findFirstCurio(lv, TerramityModItems.GLASS_RING.get());
        if (found.isEmpty()) {
            return;
        }
        if (event != null && event.isCancelable()) {
            event.setCanceled(true);
        } else if (event != null && event.hasResult()) {
            event.setResult(Event.Result.DENY);
        }
        lv.setHealth(1.0F);
        TmWave3Helper.playSoundServer(world, x, y, z, GLASS_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);
        ItemStack stack = found.get().stack();
        if (stack.hurt(1, RandomSource.create(), null)) {
            stack.shrink(1);
            stack.setDamageValue(0);
        }
    }
}
