package com.qwer.visuals.gui;

import com.qwer.visuals.config.ConfigManager;
import com.qwer.visuals.module.HudModule;
import com.qwer.visuals.module.ModuleManager;
import com.qwer.visuals.util.Animation;
import com.qwer.visuals.util.FrameSync;
import com.qwer.visuals.util.Glass;
import com.qwer.visuals.util.Render2D;
import com.qwer.visuals.util.ThemeManager;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Редактор HUD: перетаскивание HudModule ЛКМ, сброс позиции ПКМ, направляющие по центру экрана. */
public final class HudEditorScreen extends Screen {
    private static final int GRID = 32, SNAP = 4;
    private static final float OPEN_TIME = 0.18f;
    private static final String HINT = "ЛКМ — перетащить   ·   ПКМ — сбросить позицию   ·   ESC — выйти";

    private final Screen parent;
    private HudModule active, hovered;
    private int grabX, grabY, hintW;
    private boolean snapX, snapY;
    private double openStart;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("HUD Editor"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        openStart = FrameSync.time();
        hintW = Render2D.width(HINT) + 20;
        active = null;
        hovered = null;
        snapX = false;
        snapY = false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        // свой фон рисуется в render()
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }

    @Override
    public void removed() {
        if (active != null) {
            active.endDrag();
            active = null;
        }
        ConfigManager.save();
        super.removed();
    }

    // ----------------------------------------------------------------- render

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        Glass.sync(ModuleManager.glass);
        ThemeManager tm = ThemeManager.get();
        float t = (float) ((FrameSync.time() - openStart) / OPEN_TIME);
        float e = Animation.instant ? 1f : FrameSync.smoothstep(t);
        Render2D.alpha = e;
        int cr = Math.min(Math.round(tm.getCornerRadius()), 6);

        g.fill(0, 0, width, height, Render2D.a(0x44000000));

        // сетка
        int gc = Render2D.a(0x12FFFFFF);
        for (int x = GRID; x < width; x += GRID) g.fill(x, 0, x + 1, height, gc);
        for (int y = GRID; y < height; y += GRID) g.fill(0, y, width, y + 1, gc);

        // направляющие по центру
        int cx = width / 2, cy = height / 2;
        int vc = Render2D.a(snapX ? tm.getAnimatedColor(0, 0xE0) : 0x4CFFFFFF);
        int hc = Render2D.a(snapY ? tm.getAnimatedColor(4, 0xE0) : 0x4CFFFFFF);
        g.fill(cx, 0, cx + 1, height, vc);
        g.fill(0, cy, width, cy + 1, hc);

        HudModule[] list = ModuleManager.hudModules();

        hovered = null;
        if (active == null) {
            for (int i = list.length - 1; i >= 0; i--) {
                HudModule m = list[i];
                if (m.isEnabled() && m.draggable() && m.hit(mx, my)) {
                    hovered = m;
                    break;
                }
            }
        }

        boolean glow = tm.isGlowEnabled();
        for (int i = 0; i < list.length; i++) {
            HudModule m = list[i];
            if (!m.isEnabled() || m.hudW() <= 0) continue;
            int fx = m.hudX() - 2, fy = m.hudY() - 2, fw = m.hudW() + 4, fh = m.hudH() + 4;
            boolean act = m == active;
            m.hoverAnim.set(act || m == hovered ? 1f : 0f);
            float hv = m.hoverAnim.update(16f);

            int col;
            if (act) col = tm.getAnimatedColor(i, 0xFF);
            else if (!m.draggable()) col = 0x66FF9A9A;
            else col = Render2D.lerp(0x77FFFFFF, 0xDDFFFFFF, hv);

            if (hv > 0.01f) {
                Render2D.rounded(g, fx, fy, fw, fh, cr, Render2D.argb((int) (0x2A * hv), 0xFFFFFF), Render2D.argb((int) (0x12 * hv), 0xFFFFFF));
            }
            if (act && glow) {
                Render2D.rounded(g, fx - 2, fy - 2, fw + 4, fh + 4, cr + 2, tm.getAnimatedColor(i, 0x2C), tm.getAnimatedColor(i + 4, 0x18));
            }
            Render2D.border(g, fx, fy, fw, fh, cr, col);

            int ly = fy - 11 >= 0 ? fy - 11 : fy + fh + 3;
            Render2D.text(g, m.name, fx + 1, ly, act ? tm.getAnimatedColor(i, 0xFF) : 0xFFE8F2FF, true);
        }

        // подсказка
        int hx = width / 2 - hintW / 2, hy = height - 28;
        Glass.capsule(g, hx, hy, hintW, 18, 9, 0f, 0f);
        Render2D.text(g, HINT, hx + 10, hy + 5, 0xFFFFFFFF, true);

        Render2D.alpha = 1f;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mx = (int) click.x(), my = (int) click.y();
        int b = click.button();
        HudModule[] list = ModuleManager.hudModules();
        for (int i = list.length - 1; i >= 0; i--) {
            HudModule m = list[i];
            if (!m.isEnabled() || !m.draggable() || !m.hit(mx, my)) continue;
            if (b == 0 && m.startDrag(mx, my)) {
                active = m;
                grabX = mx - m.hudX();
                grabY = my - m.hudY();
            } else if (b == 1) {
                m.resetPosition();
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (active == null) return super.mouseDragged(click, offsetX, offsetY);
        int mx = (int) click.x(), my = (int) click.y();

        int ccx = mx - grabX + active.hudW() / 2;
        snapX = Math.abs(ccx - width / 2) <= SNAP;
        if (snapX) mx += width / 2 - ccx;

        int ccy = my - grabY + active.hudH() / 2;
        snapY = Math.abs(ccy - height / 2) <= SNAP;
        if (snapY) my += height / 2 - ccy;

        active.dragTo(mx, my);
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (active != null) {
            active.endDrag();
            active = null;
            snapX = false;
            snapY = false;
            return true;
        }
        return super.mouseReleased(click);
    }
}
