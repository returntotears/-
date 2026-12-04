package com.qwer.visuals.util;

import com.qwer.visuals.module.impl.GlassStyleModule;
import net.minecraft.client.gui.DrawContext;

/** Единый стиль Liquid Glass: панели, капсулы, блики, обводки. */
public final class Glass {
    public static int accent = 0x7CC8FF;
    public static float opacity = 1f;

    private Glass() {}

    public static void sync(GlassStyleModule gs) {
        accent = gs.accent();
        opacity = gs.glassOpacity();
    }

    /** Большая стеклянная панель (ClickGUI). */
    public static void panel(DrawContext g, int x, int y, int w, int h, int r) {
        ThemeManager tm = ThemeManager.get();
        r = Math.round(tm.getCornerRadius());
        int bg = tm.getBackgroundColor();
        int border = 0x84FFFFFF;
        if (tm.isGlowEnabled()) {
            int idx = (x + y) >> 4;
            Render2D.rounded(g, x - 2, y - 2, w + 4, h + 4, r + 2, tm.getAnimatedColor(idx, 0x14), tm.getAnimatedColor(idx + 4, 0x0A));
            Render2D.rounded(g, x - 1, y - 1, w + 2, h + 2, r + 1, tm.getAnimatedColor(idx, 0x22), tm.getAnimatedColor(idx + 4, 0x14));
            border = tm.getAnimatedColor(idx, 0xC0);
        }
        Render2D.rounded(g, x - 2, y + 1, w + 4, h + 4, r + 2, 0x0E000000, 0x0E000000);
        Render2D.rounded(g, x - 1, y + 2, w + 2, h + 1, r + 1, 0x16000000, 0x16000000);
        int top = Render2D.mulAlpha(bg, opacity);
        int bot = Render2D.mulAlpha(bg, opacity * 0.56f);
        Render2D.rounded(g, x, y, w, h, r, top, bot);
        // specular highlight
        Render2D.rounded(g, x + 1, y + 1, w - 2, Math.max(6, Math.min(h / 3, 46)), Math.max(2, r - 1), 0x40FFFFFF, 0x00FFFFFF);
        Render2D.border(g, x, y, w, h, r, border);
    }

    /**
     * Стеклянная капсула/кнопка.
     * @param hover 0..1 подсветка при наведении
     * @param act   0..1 окрашивание акцентом (активный модуль)
     */
    public static void capsule(DrawContext g, int x, int y, int w, int h, int r, float hover, float act) {
        ThemeManager tm = ThemeManager.get();
        r = Math.round(tm.getCornerRadius());
        int bg = tm.getBackgroundColor();
        int borderAlpha = 0x84 + (int) (hover * 0x54);
        int border = 0x00FFFFFF | (borderAlpha << 24);
        if (tm.isGlowEnabled()) {
            int idx = (x + y) >> 4;
            Render2D.rounded(g, x - 1, y - 1, w + 2, h + 2, r + 1, tm.getAnimatedColor(idx, 0x10 + (int) (hover * 0x20)), tm.getAnimatedColor(idx + 2, 0x08 + (int) (hover * 0x14)));
            border = tm.getAnimatedColor(idx, borderAlpha);
        }
        Render2D.rounded(g, x, y + 2, w, h, r, 0x1E000000, 0x1E000000);
        int top = Render2D.mulAlpha(Render2D.lerp(Render2D.mulAlpha(bg, 0.75f), Render2D.mulAlpha(bg, 1.1f), hover), opacity);
        int bot = Render2D.mulAlpha(Render2D.lerp(Render2D.mulAlpha(bg, 0.35f), Render2D.mulAlpha(bg, 0.7f), hover), opacity);
        if (act > 0.01f) {
            top = Render2D.lerp(top, Render2D.argb(0xCC, accent), act);
            bot = Render2D.lerp(bot, Render2D.argb(0x88, accent), act);
        }
        Render2D.rounded(g, x, y, w, h, r, top, bot);
        Render2D.rounded(g, x + 1, y + 1, w - 2, Math.max(3, h / 2), Math.max(1, r - 1), 0x58FFFFFF, 0x04FFFFFF);
        Render2D.border(g, x, y, w, h, r, border);
    }
}
