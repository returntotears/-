package com.qwer.visuals.util;

/**
 * Экспоненциальное сглаживание, независимое от FPS (считается по System.nanoTime()).
 * Не создаёт объектов во время update().
 */
public final class Animation {
    /** Если true — все анимации мгновенно прыгают к цели. */
    public static boolean instant = false;

    private float value;
    private float target;
    private long last;

    public Animation(float initial) {
        this.value = initial;
        this.target = initial;
        this.last = System.nanoTime();
    }

    public void set(float target) {
        this.target = target;
    }

    public void snap(float v) {
        this.value = v;
        this.target = v;
    }

    public float get() {
        return value;
    }

    public float update(float speed) {
        long now = System.nanoTime();
        float dt = (now - last) * 1.0e-9f;
        last = now;
        if (dt > 0.1f) dt = 0.1f;
        if (instant) {
            value = target;
            return value;
        }
        if (value != target) {
            value += (target - value) * (1f - (float) Math.exp(-speed * dt));
            if (Math.abs(target - value) < 0.002f) value = target;
        }
        return value;
    }
}
