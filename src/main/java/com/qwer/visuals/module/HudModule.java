package com.qwer.visuals.module;

import com.google.gson.JsonObject;
import com.qwer.visuals.config.ConfigManager;
import com.qwer.visuals.module.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Модуль, рисующийся на HUD. */
public abstract class HudModule extends Module {

    /** Скрытая настройка: позиция после перетаскивания (в GUI не отображается, высота 0). */
    private static final class PosSetting extends Setting {
        int x, y;
        boolean custom;

        PosSetting() {
            super("Position");
        }

        @Override
        public int height() {
            return 0;
        }

        @Override
        public void save(JsonObject o) {
            o.addProperty("posX", x);
            o.addProperty("posY", y);
            o.addProperty("posCustom", custom);
        }

        @Override
        public void load(JsonObject o) {
            if (o.has("posX")) x = o.get("posX").getAsInt();
            if (o.has("posY")) y = o.get("posY").getAsInt();
            if (o.has("posCustom")) custom = o.get("posCustom").getAsBoolean();
        }
    }

    private final PosSetting pos = add(new PosSetting());

    private int bx, by, bw, bh;
    private int lastSw = 1, lastSh = 1;
    private boolean dragging;
    private int grabX, grabY;

    protected HudModule(String name, String description) {
        super(name, description, Category.HUD);
    }

    /** Участвует ли модуль в вертикальном стеке слева сверху. */
    public boolean stacked() {
        return true;
    }

    /** @return высота нарисованного элемента (для стека). */
    public abstract int renderHud(DrawContext g, MinecraftClient mc, int x, int y, int sw, int sh);

    // ----------------------------------------------- позиция и границы

    /** Запоминает прямоугольник, нарисованный в этом кадре (для рамки в редакторе). */
    protected final void setBounds(int x, int y, int w, int h) {
        bx = x;
        by = y;
        bw = w;
        bh = h;
    }

    /**
     * Определяет позицию модуля в этом кадре: пользовательскую (если перетащен) или
     * переданную по умолчанию, ограничивая её экраном. Запоминает границы и размер экрана.
     * Результат доступен через hudX() / hudY().
     */
    protected final void place(int defX, int defY, int w, int h, int sw, int sh) {
        int px = pos.custom ? pos.x : defX;
        int py = pos.custom ? pos.y : defY;
        px = Math.max(0, Math.min(sw - w, px));
        py = Math.max(0, Math.min(sh - h, py));
        lastSw = sw;
        lastSh = sh;
        setBounds(px, py, w, h);
    }

    /** Задана ли пользовательская позиция (модуль был перетащен). */
    protected final boolean hasCustomPos() {
        return pos.custom;
    }

    public int hudX() {
        return bx;
    }

    public int hudY() {
        return by;
    }

    public int hudW() {
        return bw;
    }

    public int hudH() {
        return bh;
    }

    // ----------------------------------------------- редактор HUD

    /** Поддерживает ли модуль перетаскивание в редакторе HUD. */
    public boolean draggable() {
        return false;
    }

    public boolean hit(int mx, int my) {
        return bw > 0 && mx >= bx && mx < bx + bw && my >= by && my < by + bh;
    }

    public boolean startDrag(int mx, int my) {
        if (!draggable() || !hit(mx, my)) return false;
        dragging = true;
        grabX = mx - bx;
        grabY = my - by;
        return true;
    }

    public void dragTo(int mx, int my) {
        if (!dragging) return;
        pos.x = Math.max(0, Math.min(lastSw - bw, mx - grabX));
        pos.y = Math.max(0, Math.min(lastSh - bh, my - grabY));
        pos.custom = true;
    }

    public void endDrag() {
        if (!dragging) return;
        dragging = false;
        ConfigManager.save();
    }

    public boolean isDragging() {
        return dragging;
    }

    public void resetPosition() {
        pos.custom = false;
        dragging = false;
        ConfigManager.save();
    }
}
