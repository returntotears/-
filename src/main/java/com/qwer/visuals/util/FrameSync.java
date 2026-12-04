package com.qwer.visuals.util;

/**
 * FrameSync: единый источник времени для всех анимаций (System.nanoTime()).
 * beginFrame() вызывается один раз за кадр корневым рендерером (HUD / главное меню).
 */
public final class FrameSync {
    private static final long START = System.nanoTime();
    private static long frameNano = START;
    private static float dt = 0.016f;

    private FrameSync() {}

    public static void beginFrame() {
        long n = System.nanoTime();
        float d = (n - frameNano) * 1.0e-9f;
        dt = d > 0.1f ? 0.1f : d;
        frameNano = n;
    }

    /** Время кадра в секундах (с ограничением 0.1 c). */
    public static float dt() {
        return dt;
    }

    /** Секунды с момента загрузки мода. */
    public static double time() {
        return (System.nanoTime() - START) * 1.0e-9;
    }

    public static float smoothstep(float x) {
        if (x <= 0f) return 0f;
        if (x >= 1f) return 1f;
        return x * x * (3f - 2f * x);
    }
}
