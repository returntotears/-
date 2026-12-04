package com.qwer.visuals.gui;

import com.qwer.visuals.util.Animation;
import com.qwer.visuals.util.Glass;
import com.qwer.visuals.util.Render2D;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix3x2fStack;

/** Кнопка-капсула Liquid Glass с плавным увеличением при наведении. */
public final class GlassButton {
    public final int x, y, w, h;
    private final String label;
    private final Runnable action;
    private final Animation hover = new Animation(0f);
    private final Animation press = new Animation(0f);

    public GlassButton(int x, int y, int w, int h, String label, Runnable action) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.label = label;
        this.action = action;
    }

    public boolean contains(int mx, int my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public void render(DrawContext g, int mx, int my) {
        hover.set(contains(mx, my) ? 1f : 0f);
        float hv = hover.update(14f);
        float pr = press.update(22f);
        float s = 1f + 0.045f * hv - 0.03f * pr;

        Matrix3x2fStack m = g.getMatrices();
        float cx = x + w * 0.5f, cy = y + h * 0.5f;
        m.pushMatrix();
        m.translate(cx, cy);
        m.scale(s, s);
        m.translate(-cx, -cy);

        Glass.capsule(g, x, y, w, h, h / 2, hv, 0f);
        Render2D.textC(g, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF, true);

        m.popMatrix();
    }

    public boolean click(int mx, int my) {
        if (!contains(mx, my)) return false;
        press.snap(1f);
        press.set(0f);
        action.run();
        return true;
    }
}
