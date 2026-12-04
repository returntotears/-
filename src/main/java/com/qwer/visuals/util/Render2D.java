package com.qwer.visuals.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Низкоуровневые 2D-примитивы: скруглённые прямоугольники, обводка, круги, текст. */
public final class Render2D {
    /** Глобальный множитель альфы для всего, что рисуется через Render2D. */
    public static float alpha = 1f;

    private static final float[][] INSETS = new float[65][];

    private Render2D() {}

    public static TextRenderer font() {
        return MinecraftClient.getInstance().textRenderer;
    }

    public static int argb(int a, int rgb) {
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public static int mulAlpha(int c, float f) {
        int a = (int) ((c >>> 24) * f);
        if (a < 0) a = 0;
        else if (a > 255) a = 255;
        return (a << 24) | (c & 0xFFFFFF);
    }

    /** Применяет глобальный alpha. */
    public static int a(int c) {
        return alpha >= 0.999f ? c : mulAlpha(c, alpha);
    }

    public static int lerp(int c1, int c2, float t) {
        if (t <= 0f) return c1;
        if (t >= 1f) return c2;
        int a1 = c1 >>> 24, r1 = (c1 >> 16) & 255, g1 = (c1 >> 8) & 255, b1 = c1 & 255;
        int a2 = c2 >>> 24, r2 = (c2 >> 16) & 255, g2 = (c2 >> 8) & 255, b2 = c2 & 255;
        return ((a1 + (int) ((a2 - a1) * t)) << 24)
                | ((r1 + (int) ((r2 - r1) * t)) << 16)
                | ((g1 + (int) ((g2 - g1) * t)) << 8)
                | (b1 + (int) ((b2 - b1) * t));
    }

    private static float[] insets(int r) {
        float[] t = INSETS[r];
        if (t == null) {
            t = new float[r];
            for (int i = 0; i < r; i++) {
                float dy = r - i - 0.5f;
                t[i] = r - (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
            }
            INSETS[r] = t;
        }
        return t;
    }

    private static int clampRadius(int r, int w, int h) {
        r = Math.min(r, Math.min(w, h) / 2);
        if (r > 64) r = 64;
        return Math.max(r, 0);
    }

    private static void cornerRow(DrawContext g, int x, int y, int w, int i, int col, float in) {
        if ((col >>> 24) == 0) return;
        int ix = (int) Math.ceil(in);
        int l = x + ix, rt = x + w - ix;
        if (rt > l) g.fill(l, y + i, rt, y + i + 1, col);
        if (ix > 0 && in < ix) {
            int ac = mulAlpha(col, ix - in);
            if ((ac >>> 24) != 0) {
                g.fill(l - 1, y + i, l, y + i + 1, ac);
                g.fill(rt, y + i, rt + 1, y + i + 1, ac);
            }
        }
    }

    /** Скруглённый прямоугольник с вертикальным градиентом и сглаженными краями. */
    public static void rounded(DrawContext g, int x, int y, int w, int h, int r, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        r = clampRadius(r, w, h);
        boolean flat = top == bottom;
        float den = h > 1 ? (h - 1) : 1f;
        if (r > 0) {
            float[] ins = insets(r);
            for (int i = 0; i < r; i++) {
                int col = a(flat ? top : lerp(top, bottom, i / den));
                cornerRow(g, x, y, w, i, col, ins[i]);
            }
            for (int i = h - r; i < h; i++) {
                int col = a(flat ? top : lerp(top, bottom, i / den));
                cornerRow(g, x, y, w, i, col, ins[h - 1 - i]);
            }
        }
        int m0 = r, m1 = h - r;
        if (m1 > m0) {
            int c0 = a(flat ? top : lerp(top, bottom, m0 / den));
            int c1 = a(flat ? top : lerp(top, bottom, (m1 - 1) / den));
            if ((c0 >>> 24) == 0 && (c1 >>> 24) == 0) return;
            if (c0 == c1) g.fill(x, y + m0, x + w, y + m1, c0);
            else g.fillGradient(x, y + m0, x + w, y + m1, c0, c1);
        }
    }

    private static int inI(float[] t, int r, int h, int i) {
        if (r <= 0) return 0;
        if (i < r) return Math.round(t[i]);
        if (i >= h - r) return Math.round(t[h - 1 - i]);
        return 0;
    }

    /** Тонкая (1px) обводка скруглённого прямоугольника. */
    public static void border(DrawContext g, int x, int y, int w, int h, int r, int color) {
        if (w <= 2 || h <= 2) return;
        int c = a(color);
        if ((c >>> 24) == 0) return;
        r = clampRadius(r, w, h);
        float[] t = r > 0 ? insets(r) : null;
        for (int i = 0; i < h; i++) {
            int ix = inI(t, r, h, i);
            if (i == 0 || i == h - 1) {
                g.fill(x + ix, y + i, x + w - ix, y + i + 1, c);
                continue;
            }
            int adj = (i < h / 2) ? inI(t, r, h, i - 1) : inI(t, r, h, i + 1);
            int wd = Math.max(1, adj - ix);
            g.fill(x + ix, y + i, x + ix + wd, y + i + 1, c);
            g.fill(x + w - ix - wd, y + i, x + w - ix, y + i + 1, c);
        }
    }

    /** Закрашенный круг (горизонтальными полосами высотой step). */
    public static void disc(DrawContext g, int cx, int cy, int r, int color, int step) {
        int c = a(color);
        if ((c >>> 24) == 0 || r <= 0) return;
        for (int dy = -r; dy < r; dy += step) {
            float my = dy + step * 0.5f;
            int hw = (int) Math.sqrt(r * (double) r - my * my);
            if (hw <= 0) continue;
            g.fill(cx - hw, cy + dy, cx + hw, cy + dy + step, c);
        }
    }

    public static void text(DrawContext g, String s, int x, int y, int color, boolean shadow) {
        int c = a(color);
        if ((c >>> 24) < 6) return;
        g.drawText(font(), s, x, y, c, shadow);
    }

    public static void textC(DrawContext g, String s, int cx, int y, int color, boolean shadow) {
        text(g, s, cx - font().getWidth(s) / 2, y, color, shadow);
    }

    public static int width(String s) {
        return font().getWidth(s);
    }
}
