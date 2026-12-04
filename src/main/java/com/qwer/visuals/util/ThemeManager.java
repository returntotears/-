package com.qwer.visuals.util;

/**
 * Глобальная тема клиента: пресеты, анимированный градиент (FrameSync), подложка HUD.
 * Все расчёты без аллокаций объектов.
 */
public final class ThemeManager {
    private static final ThemeManager INSTANCE = new ThemeManager();

    /** Радиан в секунду при gradientSpeed = 1. */
    private static final double WAVE_RATE = 1.5;
    /** Фазовый сдвиг между соседними offsetIndex (радианы). */
    private static final double WAVE_STEP = 0.6;

    public enum ThemePreset {
        LIQUID_GLASS(0x7CC8FF, 0xFFFFFF),
        GRAPHITE(0x2B2D31, 0x8294A8),
        OBSIDIAN(0x07070B, 0x4A1F8A),
        QUARTZ(0xFAF7F4, 0xF4B6CB),
        MINT(0x7DFFC8, 0x1FD8D0),
        MONO(0xFFFFFF, 0x8C8C8C),
        AURORA(0x2EE59D, 0x9B5CFF),
        SUNSET(0xFF8A5C, 0xE0245E),
        OCEAN(0x0B3D91, 0x00E5FF),
        SAKURA(0xFFB7D1, 0xFFFFFF);

        public final int from;
        public final int to;

        ThemePreset(int from, int to) {
            this.from = from;
            this.to = to;
        }
    }

    public enum HudStyle {
        LIQUID_GLASS(0xE6F2FF),
        OBSIDIAN(0x0A0812);

        public final int rgb;

        HudStyle(int rgb) {
            this.rgb = rgb;
        }
    }

    private ThemePreset preset = ThemePreset.LIQUID_GLASS;
    private HudStyle hudStyle = HudStyle.LIQUID_GLASS;
    private float gradientSpeed = 1.0f;
    private float backgroundAlpha = 0.45f;
    private float cornerRadius = 6.0f;
    private boolean glowEnabled = true;
    private boolean menuBlurEnabled = true;

    private int cachedBackground;
    private boolean backgroundDirty = true;

    private ThemeManager() {}

    public static ThemeManager get() {
        return INSTANCE;
    }

    /**
     * Плавно переливающийся цвет пресета.
     *
     * @param offsetIndex индекс элемента (сдвигает фазу волны)
     * @param alpha       0..255
     */
    public int getAnimatedColor(int offsetIndex, int alpha) {
        double phase = FrameSync.time() * gradientSpeed * WAVE_RATE - offsetIndex * WAVE_STEP;
        float t = (float) (0.5 + 0.5 * Math.sin(phase));
        int rgb = Render2D.lerp(preset.from, preset.to, t) & 0xFFFFFF;
        int a = alpha < 0 ? 0 : Math.min(alpha, 255);
        return (a << 24) | rgb;
    }

    /** Цвет подложки в зависимости от hudStyle и backgroundAlpha. */
    public int getBackgroundColor() {
        if (backgroundDirty) {
            cachedBackground = ((Math.round(backgroundAlpha * 255f)) << 24) | hudStyle.rgb;
            backgroundDirty = false;
        }
        return cachedBackground;
    }

    public ThemePreset getPreset() {
        return preset;
    }

    public void setPreset(ThemePreset preset) {
        if (preset != null) this.preset = preset;
    }

    public float getGradientSpeed() {
        return gradientSpeed;
    }

    public void setGradientSpeed(float v) {
        this.gradientSpeed = clamp(v, 0f, 4f);
    }

    public float getBackgroundAlpha() {
        return backgroundAlpha;
    }

    public void setBackgroundAlpha(float v) {
        this.backgroundAlpha = clamp(v, 0f, 1f);
        this.backgroundDirty = true;
    }

    public HudStyle getHudStyle() {
        return hudStyle;
    }

    public void setHudStyle(HudStyle style) {
        if (style == null) return;
        this.hudStyle = style;
        this.backgroundDirty = true;
    }

    public float getCornerRadius() {
        return cornerRadius;
    }

    public void setCornerRadius(float v) {
        this.cornerRadius = clamp(v, 0f, 10f);
    }

    public boolean isGlowEnabled() {
        return glowEnabled;
    }

    public void setGlowEnabled(boolean glowEnabled) {
        this.glowEnabled = glowEnabled;
    }

    public boolean isMenuBlurEnabled() {
        return menuBlurEnabled;
    }

    public void setMenuBlurEnabled(boolean menuBlurEnabled) {
        this.menuBlurEnabled = menuBlurEnabled;
    }

    private static float clamp(float v, float min, float max) {
        return v < min ? min : Math.min(v, max);
    }
}
