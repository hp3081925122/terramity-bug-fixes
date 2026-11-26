package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.network.ActiveAbilityMessage;
import net.mcreator.terramity.network.ArmorSetBonusAbilityMessage;
import net.mcreator.terramity.network.DashAbilityMessage;
import net.mcreator.terramity.network.DoubleJumpMessage;
import net.mcreator.terramity.network.FireGunMessage;
import net.mcreator.terramity.network.SlamMessage;
import net.mcreator.terramity.network.SwordSwingKeybindMessage;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 加固全部 7 个按键类 C2S 网络包的发送者合法性校验：
 * 防止断线空指针崩溃及死亡/旁观者玩家伪造发包触发主动饰品、冲刺、二段跳、下砸、套装技能、开火与挥剑。
 */
@Mixin(value = {
        ActiveAbilityMessage.class,
        ArmorSetBonusAbilityMessage.class,
        DashAbilityMessage.class,
        DoubleJumpMessage.class,
        FireGunMessage.class,
        SlamMessage.class,
        SwordSwingKeybindMessage.class
}, remap = false)
public abstract class NetworkPacketGuardMixin {
    @Inject(method = "pressAction", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$guardPressAction(Player entity, int type, int pressedms, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            return;
        }
        if (entity == null || !entity.isAlive() || entity.isRemoved() || entity.isSpectator()) {
            // 若是松键包（type == 1）且玩家仍非空，允许清理 down 标记后退出
            if (entity != null && type == 1) {
                entity.getPersistentData().putBoolean("down", false);
            }
            ci.cancel();
        }
    }
}
