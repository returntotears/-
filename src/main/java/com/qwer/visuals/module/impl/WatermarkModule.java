package com.qwer.visuals.module.impl;

import com.qwer.visuals.config.ConfigManager;
import com.qwer.visuals.module.HudModule;
import com.qwer.visuals.module.setting.BoolSetting;
import com.qwer.visuals.module.setting.ModeSetting;
import com.qwer.visuals.util.Render2D;
import com.qwer.visuals.util.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

import java.util.TimeZone;

public final class WatermarkModule extends HudModule {
    private static final String TITLE = "Qwer Visuals";
    private static final String[] TITLE_CH = new String[TITLE.length()];
    private static final int[] TITLE_CW = new int[TITLE.length()];
    private static final int DIV = 9;
    private static final int ISLAND_BG = 0xEE08080C;

    static {
        for (int i = 0; i < TITLE.length(); i++) TITLE_CH[i] = String.valueOf(TITLE.charAt(i));
    }

    private final ModeSetting style = add(new ModeSetting("Вид", "Пилюля", "Строка", "Остров", "Плашка", "Пилюля"));
    private final BoolSetting showNick = add(new BoolSetting("Ник", true));
    private final BoolSetting showFps = add(new BoolSetting("FPS", true));
    private final BoolSetting showPing = add(new BoolSetting("Пинг", true));

    // кэш строк и ширин
    private static int titleW = -1;
    private long tzOffset = TimeZone.getDefault().getOffset(System.currentTimeMillis());
    private long lastMin = -1;
    private String timeText = "00:00";
    private int timeW;
    private String nickText = "";
    private int nickW;
    private int lastFps = -1, fpsW, fpsCol = 0xFFFFFFFF;
    private String fpsText = "";
    private int lastPing = -1, pingW, pingCol = 0xFFFFFFFF;
    private String pingText = "";

    // сегменты текущего кадра (без аллокаций)
    private final String[] segText = new String[4];
    private final int[] segW = new int[4];
    private final int[] segCol = new int[4];

    public WatermarkModule() {
        super("Watermark", "Ватермарк «Qwer Visuals»: время, ник, FPS и пинг.");
    }

    private static String two(int v) {
        return v < 10 ? "0" + v : Integer.toString(v);
    }

    private boolean island() {
        return style.is("Остров");
    }

    @Override
    public boolean draggable() {
        return true;
    }

    @Override
    public boolean stacked() {
        return !hasCustomPos() && !island();
    }

    // ----------------------------------------------------------------- render

    private static void ensureTitle() {
        if (titleW >= 0) return;
        int w = 0;
        for (int i = 0; i < TITLE_CH.length; i++) {
            TITLE_CW[i] = Render2D.width(TITLE_CH[i]);
            w += TITLE_CW[i];
        }
        titleW = w;
    }

    private void drawTitle(DrawContext g, ThemeManager tm, int x, int y) {
        int cx = x;
        for (int i = 0; i < TITLE_CH.length; i++) {
            if (TITLE.charAt(i) != ' ') Render2D.text(g, TITLE_CH[i], cx, y, tm.getAnimatedColor(i, 255), true);
            cx += TITLE_CW[i];
        }
    }

    private int buildSegments(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        long mins = (now + tzOffset) / 60000L;
        if (mins != lastMin) {
            tzOffset = TimeZone.getDefault().getOffset(now);
            mins = (now + tzOffset) / 60000L;
            lastMin = mins;
            int m = (int) (mins % 1440L);
            timeText = two(m / 60) + ":" + two(m % 60);
            timeW = Render2D.width(timeText);
        }
        int n = 0;
        segText[n] = timeText;
        segW[n] = timeW;
        segCol[n++] = 0xFFE8F2FF;

        if (showNick.get()) {
            String nick = ConfigManager.displayName();
            if (!nick.equals(nickText)) {
                nickText = nick;
                nickW = Render2D.width(nick);
            }
            segText[n] = nickText;
            segW[n] = nickW;
            segCol[n++] = 0xFFFFFFFF;
        }
        if (showFps.get()) {
            int fps = mc.getCurrentFps();
            if (fps != lastFps) {
                lastFps = fps;
                fpsText = fps + " FPS";
                fpsW = Render2D.width(fpsText);
                fpsCol = fps >= 60 ? 0xFF8CFFB0 : (fps >= 30 ? 0xFFFFE08A : 0xFFFF8A8A);
            }
            segText[n] = fpsText;
            segW[n] = fpsW;
            segCol[n++] = fpsCol;
        }
        if (showPing.get()) {
            int ping = 0;
            if (!mc.isInSingleplayer() && mc.player != null && mc.getNetworkHandler() != null) {
                PlayerListEntry pe = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                if (pe != null) ping = pe.getLatency();
            }
            if (ping != lastPing) {
                lastPing = ping;
                pingText = ping + "ms";
                pingW = Render2D.width(pingText);
                pingCol = ping < 80 ? 0xFF8CFFB0 : (ping < 150 ? 0xFFFFE08A : 0xFFFF8A8A);
            }
            segText[n] = pingText;
            segW[n] = pingW;
            segCol[n++] = pingCol;
        }
        return n;
    }

    private void drawContent(DrawContext g, ThemeManager tm, int n, int cx, int y, int h, int ty) {
        drawTitle(g, tm, cx, ty);
        cx += titleW;
        for (int i = 0; i < n; i++) {
            g.fill(cx + 4, y + 3, cx + 5, y + h - 3, Render2D.a(0x44FFFFFF));
            Render2D.text(g, segText[i], cx + DIV, ty, segCol[i], true);
            cx += DIV + segW[i];
        }
    }

    @Override
    public int renderHud(DrawContext g, MinecraftClient mc, int x, int y, int sw, int sh) {
        ensureTitle();
        ThemeManager tm = ThemeManager.get();
        int n = buildSegments(mc);
        int content = titleW;
        for (int i = 0; i < n; i++) content += DIV + segW[i];

        boolean isle = island();
        boolean plate = style.is("Плашка");
        boolean pill = style.is("Пилюля");
        boolean line = !isle && !plate && !pill;

        int padX = line ? 0 : (plate ? 7 : (isle ? 9 : 10));
        int lead = isle ? 8 : 0;
        int h = line ? 11 : 20;
        int w = content + padX * 2 + lead;

        if (isle) place((sw - w) / 2, 4, w, h, sw, sh);
        else place(x, y, w, h, sw, sh);
        int px = hudX();
        int py = hudY();

        int ty = py + (h - 9) / 2 + 1;
        int cx = px + padX + lead;

        if (line) {
            drawContent(g, tm, n, cx, py, h, py + 1);
            return h;
        }

        boolean glow = tm.isGlowEnabled();
        if (plate) {
            int bg = tm.getBackgroundColor();
            int r = Math.min(Math.round(tm.getCornerRadius()), 3);
            Render2D.rounded(g, px, py, w, h, r, bg, bg);
            for (int sx = r, i = 0; sx < w - r; sx += 4, i++) {
                int seg = Math.min(4, w - r - sx);
                g.fill(px + sx, py, px + sx + seg, py + 2, Render2D.a(tm.getAnimatedColor(i, 255)));
            }
            Render2D.border(g, px, py, w, h, r, 0x33FFFFFF);
        } else if (isle) {
            int r = Math.min(h / 2, 4 + Math.round(tm.getCornerRadius()));
            if (glow) Render2D.rounded(g, px - 1, py - 1, w + 2, h + 2, r + 1, tm.getAnimatedColor(2, 0x18), tm.getAnimatedColor(5, 0x0C));
            Render2D.rounded(g, px, py + 1, w, h, r, 0x30000000, 0x18000000);
            Render2D.rounded(g, px, py, w, h, r, ISLAND_BG, ISLAND_BG);
            Render2D.border(g, px, py, w, h, r, tm.getAnimatedColor(0, 0xC0));
            Render2D.disc(g, px + padX + 2, py + h / 2, 2, tm.getAnimatedColor(0, 255), 1);
        } else {
            int r = h / 2;
            int bg = Render2D.mulAlpha(tm.getBackgroundColor(), 1.2f);
            if (glow) {
                Render2D.rounded(g, px - 3, py - 3, w + 6, h + 6, r + 3, tm.getAnimatedColor(0, 0x10), tm.getAnimatedColor(4, 0x10));
                Render2D.rounded(g, px - 2, py - 2, w + 4, h + 4, r + 2, tm.getAnimatedColor(0, 0x1C), tm.getAnimatedColor(4, 0x1C));
                Render2D.rounded(g, px - 1, py - 1, w + 2, h + 2, r + 1, tm.getAnimatedColor(0, 0x34), tm.getAnimatedColor(4, 0x34));
            }
            Render2D.rounded(g, px, py, w, h, r, bg, bg);
            Render2D.border(g, px, py, w, h, r, tm.getAnimatedColor(0, 0xE0));
        }
        drawContent(g, tm, n, cx, py, h, ty);
        return h;
    }
}
