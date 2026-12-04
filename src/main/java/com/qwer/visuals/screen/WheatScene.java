package com.qwer.visuals.screen;

import com.qwer.visuals.util.FrameSync;
import com.qwer.visuals.util.Render2D;
import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/**
 * Процедурная 2D-сцена: закат/рассвет, солнце со свечением, холмы,
 * многослойные покачивающиеся колосья и светлячки.
 * Все массивы создаются один раз в layout(); в кадре аллокаций нет.
 */
public final class WheatScene {
    private static final int COL_W = 3;
    private static final int FIREFLIES = 32;

    private static final class Layer {
        float[] x, base, hgt, phase;
        int count, segs, thick, earH;
        int stalk, ear, earHi;
        float swayK;
    }

    private final Layer back = new Layer(), mid = new Layer(), front = new Layer();
    private int w = -1, h = -1, horizonY, groundY, cols;
    private int[] hillFar, hillMid, hillNear;

    private final float[] ffx = new float[FIREFLIES], ffy = new float[FIREFLIES];
    private final float[] ffvx = new float[FIREFLIES], ffvy = new float[FIREFLIES];
    private final float[] ffph = new float[FIREFLIES];
    private final boolean[] ffBig = new boolean[FIREFLIES];

    private void layout(int nw, int nh) {
        if (nw == w && nh == h) return;
        w = nw;
        h = nh;
        horizonY = (int) (h * 0.58f);
        groundY = (int) (h * 0.70f);
        cols = w / COL_W + 2;
        hillFar = new int[cols];
        hillMid = new int[cols];
        hillNear = new int[cols];
        for (int i = 0; i < cols; i++) {
            double x = i * COL_W;
            hillFar[i] = (int) (horizonY - h * 0.020 + h * 0.018 * Math.sin(x * 0.010 + 1.3) + h * 0.010 * Math.sin(x * 0.031 + 0.4));
            hillMid[i] = (int) (horizonY + h * 0.012 + h * 0.022 * Math.sin(x * 0.007 + 4.0) + h * 0.008 * Math.sin(x * 0.023 + 2.2));
            hillNear[i] = (int) (horizonY + h * 0.050 + h * 0.020 * Math.sin(x * 0.005 + 0.7) + h * 0.006 * Math.sin(x * 0.019 + 5.1));
        }
        Random rnd = new Random(1337);
        float hg = h - groundY;
        build(back, 2, 6f, groundY + hg * 0.15f, hg * 0.10f, h * 0.11f, 2, 1, 5,
                0xFFA27A2E, 0xFFD2A646, 0xFFE6BE5C, 0.30f, rnd);
        build(mid, 2, 7f, groundY + hg * 0.45f, hg * 0.14f, h * 0.17f, 3, 1, 8,
                0xFFC09436, 0xFFE8BA4E, 0xFFF6D274, 0.34f, rnd);
        build(front, 2, 10f, groundY + hg * 0.85f, hg * 0.18f, h * 0.30f, 4, 2, 11,
                0xFFE0B042, 0xFFFFD25E, 0xFFFFE696, 0.38f, rnd);

        for (int i = 0; i < FIREFLIES; i++) {
            ffx[i] = rnd.nextFloat() * w;
            ffy[i] = h * 0.45f + rnd.nextFloat() * h * 0.55f;
            ffvx[i] = (rnd.nextFloat() - 0.5f) * 6f;
            ffvy[i] = -rnd.nextFloat() * 3f;
            ffph[i] = rnd.nextFloat() * 6.283f;
            ffBig[i] = rnd.nextFloat() < 0.3f;
        }
    }

    private void build(Layer l, int rows, float spacing, float firstBase, float rowStep, float height,
                       int segs, int thick, int earH, int stalk, int ear, int earHi, float swayK, Random rnd) {
        int per = (int) (w / spacing) + 2;
        l.count = per * rows;
        l.x = new float[l.count];
        l.base = new float[l.count];
        l.hgt = new float[l.count];
        l.phase = new float[l.count];
        l.segs = segs;
        l.thick = thick;
        l.earH = earH;
        l.stalk = stalk;
        l.ear = ear;
        l.earHi = earHi;
        l.swayK = swayK;
        int idx = 0;
        for (int r = 0; r < rows; r++) {
            float b = firstBase + r * rowStep;
            for (int i = 0; i < per; i++) {
                l.x[idx] = (i + rnd.nextFloat()) * spacing - spacing * 0.5f;
                l.base[idx] = b + (rnd.nextFloat() - 0.5f) * rowStep * 0.4f;
                l.hgt[idx] = height * (1f - 0.25f * rnd.nextFloat());
                l.phase[idx] = rnd.nextFloat() * 6.283f;
                idx++;
            }
        }
    }

    public void render(DrawContext g, int sw, int sh, double t) {
        layout(sw, sh);

        // ---- небо (плавно дрейфует между закатом и рассветом) ----
        float p = (float) (0.5 + 0.5 * Math.sin(t * 0.035));
        int sky0 = Render2D.lerp(0xFF1B2A5E, 0xFF35588F, p);
        int sky1 = Render2D.lerp(0xFF7A4A8C, 0xFFC58FB0, p);
        int sky2 = Render2D.lerp(0xFFF2845C, 0xFFFFB48A, p);
        int hor = Render2D.lerp(0xFFFFC37A, 0xFFFFE2B0, p);
        int s1 = (int) (h * 0.22f), s2 = (int) (h * 0.40f);
        g.fillGradient(0, 0, w, s1, sky0, sky1);
        g.fillGradient(0, s1, w, s2, sky1, sky2);
        g.fillGradient(0, s2, w, horizonY + 6, sky2, hor);

        // ---- солнце и свечение ----
        int sx = (int) (w * 0.68f), sy = horizonY - (int) (h * 0.025f);
        int sr = Math.max(9, (int) (h * 0.035f));
        int gstep = (int) (h * 0.011f) + 1;
        for (int k = 0; k < 7; k++) {
            Render2D.disc(g, sx, sy, sr + (7 - k) * gstep, 0x10FFB45A, 2);
        }
        Render2D.disc(g, sx, sy, sr + 3, 0x40FFF0C0, 1);
        Render2D.disc(g, sx, sy, sr, 0xFFFFF4D0, 1);

        // ---- холмы ----
        int cFar = Render2D.lerp(hor, 0xFF5B4B80, 0.55f);
        int cMid = Render2D.lerp(hor, 0xFF4A3A62, 0.72f);
        int cNear = Render2D.lerp(hor, 0xFF4A3220, 0.80f);
        for (int i = 0; i < cols; i++) {
            int x = i * COL_W;
            g.fill(x, hillFar[i], x + COL_W, groundY + 2, cFar);
        }
        for (int i = 0; i < cols; i++) {
            int x = i * COL_W;
            g.fill(x, hillMid[i], x + COL_W, groundY + 2, cMid);
        }
        for (int i = 0; i < cols; i++) {
            int x = i * COL_W;
            g.fill(x, hillNear[i], x + COL_W, groundY + 2, cNear);
        }

        // ---- земля ----
        g.fillGradient(0, groundY, w, h, 0xFF7A5524, 0xFF4A3014);

        // ---- колосья ----
        drawLayer(g, back, t);
        drawLayer(g, mid, t);
        drawLayer(g, front, t);

        // ---- тёплая дымка и виньетки ----
        g.fillGradient(0, horizonY - (int) (h * 0.06f), w, groundY + (int) (h * 0.05f), 0x00FFC890, 0x26FFC890);
        g.fillGradient(0, (int) (h * 0.78f), w, h, 0x00000000, 0x55120800);
        g.fillGradient(0, 0, w, (int) (h * 0.20f), 0x30000000, 0x00000000);

        // ---- светлячки / пылинки ----
        drawFireflies(g, t);
    }

    private void drawLayer(DrawContext g, Layer l, double t) {
        final int segs = l.segs, thick = l.thick, earH = l.earH;
        final int e1 = Math.max(1, earH * 2 / 5), e2 = earH * 3 / 4;
        for (int i = 0; i < l.count; i++) {
            float bx = l.x[i];
            double wind = Math.sin(t * 0.85 + bx * 0.011) * 0.65
                    + Math.sin(t * 0.33 + bx * 0.0035 + 1.7) * 0.35
                    + Math.sin(t * 2.1 + l.phase[i]) * 0.12;
            float hh = l.hgt[i];
            float sway = (float) (wind * hh * l.swayK);
            int by = (int) l.base[i];
            int px = (int) bx, py = by;
            for (int s = 1; s <= segs; s++) {
                float tt = s / (float) segs;
                int cx = (int) (bx + sway * tt * tt);
                int cy = (int) (by - hh * tt);
                int mx = (px + cx) >> 1;
                g.fill(mx, cy, mx + thick, py, l.stalk);
                if (Math.abs(cx - px) > 1) {
                    g.fill(Math.min(px, cx), cy, Math.max(px, cx) + thick, cy + 1, l.stalk);
                }
                px = cx;
                py = cy;
            }
            g.fill(px - 1, py - e1, px + thick + 1, py, l.ear);
            g.fill(px - 1, py - e2, px + thick + 1, py - e1, l.earHi);
            g.fill(px, py - earH, px + thick, py - e2, l.ear);
        }
    }

    private void drawFireflies(DrawContext g, double t) {
        float dt = FrameSync.dt();
        float wind = (float) Math.sin(t * 0.5) * 4f + 4f;
        for (int i = 0; i < FIREFLIES; i++) {
            ffx[i] += (ffvx[i] + wind) * dt;
            ffy[i] += (ffvy[i] + (float) Math.sin(t * 0.8 + ffph[i]) * 5f) * dt;
            if (ffx[i] > w + 4) ffx[i] = -4;
            else if (ffx[i] < -4) ffx[i] = w + 4;
            if (ffy[i] < h * 0.40f) ffy[i] = h + 2;

            float tw = 0.5f + 0.5f * (float) Math.sin(t * (1.2 + ffph[i] * 0.15) + ffph[i] * 3.1);
            int a = (int) (tw * tw * 255f);
            if (a < 8) continue;
            int x = (int) ffx[i], y = (int) ffy[i];
            int sz = ffBig[i] ? 2 : 1;
            g.fill(x - 2, y - 2, x + 2 + sz, y + 2 + sz, Render2D.argb(a >> 3, 0xFFD27A));
            g.fill(x - 1, y - 1, x + 1 + sz, y + 1 + sz, Render2D.argb(a >> 1, 0xFFE6A0));
            g.fill(x, y, x + sz, y + sz, Render2D.argb(a, 0xFFE8C0));
        }
    }
}
