package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWave3Helper;
import net.mcreator.terramity.TerramityMod;
import net.mcreator.terramity.init.TerramityModEnchantments;
import net.mcreator.terramity.init.TerramityModItems;
import net.mcreator.terramity.item.OverclockedMicrowaveItem;
import net.mcreator.terramity.procedures.MicrowaveLaserProcedure;
import net.mcreator.terramity.procedures.OverclockedMicrowaveRightclickedProcedure;
import net.mcreator.terramity.procedures.QuickerCoolingCooldownReductionProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 OverclockedMicrowaveRightclickedProcedure：
 * 在延时发射与音效回调中校验玩家存活与实时位置，防止死亡后原地开火与发声。
 */
@Mixin(value = OverclockedMicrowaveRightclickedProcedure.class, remap = false)
public abstract class OverclockedMicrowaveFixMixin {
    private static final ResourceLocation OPEN_SOUND = new ResourceLocation("terramity", "microwave_open");
    private static final ResourceLocation CLOSE_SOUND = new ResourceLocation("terramity", "microwave_close");
    private static final ResourceLocation READY_SOUND = new ResourceLocation("terramity", "microwave_ready");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safeMicrowaveFire(
            LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci
    ) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixCombatCuriosAndProjectiles)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || itemstack == null || itemstack.isEmpty()) {
            return;
        }
        double cooldownTime = EnchantmentHelper.getItemEnchantmentLevel(TerramityModEnchantments.QUICKER_COOLING.get(), itemstack) != 0
                ? 400.0 * QuickerCoolingCooldownReductionProcedure.execute(world, itemstack)
                : 400.0;

        TmWave3Helper.playSoundServer(world, entity.getX(), entity.getY(), entity.getZ(), OPEN_SOUND, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (!world.isClientSide() && !(entity instanceof Player p && p.getAbilities().instabuild)) {
            if (itemstack.hurt(1, RandomSource.create(), null)) {
                itemstack.shrink(1);
                itemstack.setDamageValue(0);
            }
        }

        boolean overclocked = EnchantmentHelper.getItemEnchantmentLevel(TerramityModEnchantments.OVERCLOCKED.get(), itemstack) != 0;
        if (itemstack.getItem() instanceof OverclockedMicrowaveItem) {
            itemstack.getOrCreateTag().putString("geckoAnim", overclocked ? "overclocked" : "fire");
        }
        int fireDelay = overclocked ? 8 : 28;
        int closeDelay = overclocked ? 34 : 54;

        if (!world.isClientSide()) {
            TerramityMod.queueServerWork(fireDelay, () -> {
                if (!entity.isAlive() || entity.isRemoved() || itemstack.isEmpty()) {
                    return;
                }
                if (entity instanceof LivingEntity lv
                        && (lv.getMainHandItem().is(TerramityModItems.OVERCLOCKED_MICROWAVE.get())
                        || lv.getOffhandItem().is(TerramityModItems.OVERCLOCKED_MICROWAVE.get()))) {
                    MicrowaveLaserProcedure.execute(entity.level(), entity.getX(), entity.getY(), entity.getZ(), entity, itemstack);
                }
            });
            TerramityMod.queueServerWork(closeDelay, () -> {
                if (entity.isAlive() && !entity.isRemoved()) {
                    TmWave3Helper.playSoundServer(entity.level(), entity.getX(), entity.getY(), entity.getZ(), CLOSE_SOUND, SoundSource.PLAYERS, 1.0F, 1.0F);
                }
            });
            TerramityMod.queueServerWork(Math.max(1, (int) cooldownTime), () -> {
                if (entity.isAlive() && !entity.isRemoved()) {
                    TmWave3Helper.playSoundServer(entity.level(), entity.getX(), entity.getY(), entity.getZ(), READY_SOUND, SoundSource.PLAYERS, 1.0F, 1.0F);
                }
            });
        }
        if (entity instanceof Player player) {
            player.getCooldowns().addCooldown(itemstack.getItem(), Math.max(1, (int) cooldownTime));
        }
    }
}
