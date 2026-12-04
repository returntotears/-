package com.qwer.visuals.module.setting;

import com.google.gson.JsonObject;

public final class BoolSetting extends Setting {
    private boolean value;

    public BoolSetting(String name, boolean def) {
        super(name);
        this.value = def;
        anim.snap(def ? 1f : 0f);
    }

    public boolean get() {
        return value;
    }

    public void set(boolean v) {
        value = v;
    }

    public void toggle() {
        value = !value;
    }

    @Override
    public int height() {
        return 16;
    }

    @Override
    public void save(JsonObject o) {
        o.addProperty(name, value);
    }

    @Override
    public void load(JsonObject o) {
        if (o.has(name)) {
            value = o.get(name).getAsBoolean();
            anim.snap(value ? 1f : 0f);
        }
    }
}
