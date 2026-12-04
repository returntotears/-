package com.qwer.visuals.module.impl;

import com.qwer.visuals.module.HudModule;
import com.qwer.visuals.module.setting.BoolSetting;
import com.qwer.visuals.util.Glass;
import com.qwer.visuals.util.Render2D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class FpsModule extends HudModule {
    private final BoolSetting colorize = add(new BoolSetting("Color by value", true));
    private int lastFps = -1;
    private String num = "";

    public FpsModule() {
        super("FPS Counter", "Счётчик FPS на стеклянной плашке.");
    }

    @Override
    public int renderHud(DrawContext g, MinecraftClient mc, int x, int y, int sw, int sh) {
        int fps = mc.getCurrentFps();
        if (fps != lastFps) {
            lastFps = fps;
            num = Integer.toString(fps);
        }
        int wl = Render2D.width("FPS ");
        int wn = Render2D.width(num);
        int w = 16 + wl + wn;
        Glass.capsule(g, x, y, w, 18, 9, 0f, 0f);
        int col = 0xFFFFFFFF;
        if (colorize.get()) col = fps >= 60 ? 0xFF8CFFB0 : (fps >= 30 ? 0xFFFFE08A : 0xFFFF8A8A);
        Render2D.text(g, "FPS ", x + 8, y + 5, 0xE0E8F2FF, true);
        Render2D.text(g, num, x + 8 + wl, y + 5, col, true);
        return 18;
    }
}
