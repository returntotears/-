package com.qwer.visuals.module.setting;

import com.google.gson.JsonObject;

public final class ModeSetting extends Setting {
    public final String[] modes;
    private int index;

    public ModeSetting(String name, String def, String... modes) {
        super(name);
        this.modes = modes;
        setByName(def);
    }

    public String get() {
        return modes[index];
    }

    public int index() {
        return index;
    }

    public boolean is(String mode) {
        return modes[index].equals(mode);
    }

    public void next() {
        index = (index + 1) % modes.length;
    }

    public void prev() {
        index = (index - 1 + modes.length) % modes.length;
    }

    public void setByName(String n) {
        for (int i = 0; i < modes.length; i++) {
            if (modes[i].equalsIgnoreCase(n)) {
                index = i;
                return;
            }
        }
    }

    @Override
    public int height() {
        return 17;
    }

    @Override
    public void save(JsonObject o) {
        o.addProperty(name, modes[index]);
    }

    @Override
    public void load(JsonObject o) {
        if (o.has(name)) setByName(o.get(name).getAsString());
    }
}
