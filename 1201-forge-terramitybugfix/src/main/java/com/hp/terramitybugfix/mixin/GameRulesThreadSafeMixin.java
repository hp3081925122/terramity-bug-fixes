package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import java.util.Map;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 TerramityModGameRules（及其他模组）在并行 Mod 加载阶段无锁并发写入非线程安全 TreeMap GAME_RULE_TYPES 的竞态隐患。
 */
@Mixin(GameRules.class)
public abstract class GameRulesThreadSafeMixin {
    @Redirect(
            method = "register",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"
            )
    )
    private static Object terramitybugfix$synchronizedGameRulePut(Map<Object, Object> map, Object key, Object value) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenNetworkAndPortableInventories)) {
            return map.put(key, value);
        }
        synchronized (map) {
            return map.put(key, value);
        }
    }
}
