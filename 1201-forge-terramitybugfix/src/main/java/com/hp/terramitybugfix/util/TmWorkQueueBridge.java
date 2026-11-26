package com.hp.terramitybugfix.util;

/**
 * 延迟队列静态桥接接口，用于在停服时安全清空 TerramityMod.workQueue。
 */
public final class TmWorkQueueBridge {
    private static Runnable clearAction;

    private TmWorkQueueBridge() {
    }

    public static void registerClearAction(Runnable action) {
        clearAction = action;
    }

    public static void clearWorkQueue() {
        if (clearAction != null) {
            clearAction.run();
        }
    }
}
