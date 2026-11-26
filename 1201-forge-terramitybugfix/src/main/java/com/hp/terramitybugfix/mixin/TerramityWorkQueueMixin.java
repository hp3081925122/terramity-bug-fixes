package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.TerramityBugfixMod;
import com.hp.terramitybugfix.config.TmBugfixConfig;
import com.hp.terramitybugfix.util.TmWorkQueueBridge;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import net.mcreator.terramity.TerramityMod;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 加固 TerramityMod.workQueue 延迟任务队列：
 * 1. 将 tick <= 0 钳位为至少 1，根治负值/0 tick 任务永不触发且永久泄漏；
 * 2. 停服时通过桥接安全清空残留任务，防止跨存档污染；
 * 3. 单任务抛异常时记录日志并隔离，绝不阻断其余延迟任务与服务端主循环。
 */
@Mixin(value = TerramityMod.class, remap = false)
public abstract class TerramityWorkQueueMixin {
    @Shadow
    @Final
    private static Collection<AbstractMap.SimpleEntry<Runnable, Integer>> workQueue;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void terramitybugfix$registerQueueCleaner(CallbackInfo ci) {
        TmWorkQueueBridge.registerClearAction(() -> {
            int remaining = workQueue.size();
            workQueue.clear();
            if (remaining > 0) {
                TerramityBugfixMod.LOGGER.info("[TerramityBugFix] Cleared {} leftover workQueue tasks on server stop", remaining);
            }
        });
    }

    @ModifyVariable(method = "queueServerWork", at = @At("HEAD"), argsOnly = true, index = 0)
    private static int terramitybugfix$clampMinTick(int tick) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenWorkQueue)) {
            return tick;
        }
        return Math.max(1, tick);
    }

    @Inject(method = "queueServerWork", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$rejectNullAction(int tick, Runnable action, CallbackInfo ci) {
        if (TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenWorkQueue) && action == null) {
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void terramitybugfix$safeTick(TickEvent.ServerTickEvent event, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.hardenWorkQueue)) {
            return;
        }
        ci.cancel();
        if (event.phase != TickEvent.Phase.END || workQueue.isEmpty()) {
            return;
        }
        List<AbstractMap.SimpleEntry<Runnable, Integer>> ready = new ArrayList<>();
        Iterator<AbstractMap.SimpleEntry<Runnable, Integer>> it = workQueue.iterator();
        while (it.hasNext()) {
            AbstractMap.SimpleEntry<Runnable, Integer> entry = it.next();
            if (entry == null || entry.getKey() == null) {
                it.remove();
                continue;
            }
            int next = entry.getValue() - 1;
            entry.setValue(next);
            if (next <= 0) {
                ready.add(entry);
                it.remove();
            }
        }
        for (AbstractMap.SimpleEntry<Runnable, Integer> task : ready) {
            try {
                task.getKey().run();
            } catch (Throwable t) {
                TerramityBugfixMod.LOGGER.error("[TerramityBugFix] Isolated exception in TerramityMod.workQueue task", t);
            }
        }
    }
}
