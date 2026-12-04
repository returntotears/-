package com.qwer.visuals.module.setting;

import com.google.gson.JsonObject;
import com.qwer.visuals.util.Animation;

public abstract class Setting {
    public final String name;
    /** Анимация состояния: переключатель / ползунок / подсветка. */
    public final Animation anim = new Animation(0f);

    // Раскладка, заполняется ClickGUI при отрисовке
    public int rx, ry, rw, rh;
    public boolean laidOut;

    protected Setting(String name) {
        this.name = name;
    }

    /** Высота строки настройки в ClickGUI. */
    public abstract int height();

    public abstract void save(JsonObject o);

    public abstract void load(JsonObject o);
}
