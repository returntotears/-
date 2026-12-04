package com.qwer.visuals.module.setting;

import com.google.gson.JsonObject;

import java.util.Locale;

public final class NumberSetting extends Setting {
    public final double min, max, step;
    private double value;
    private String text = "";

    public NumberSetting(String name, double def, double min, double max, double step) {
        super(name);
        this.min = min;
        this.max = max;
        this.step = step;
        set(def);
        anim.snap(norm());
    }

    public double get() {
        return value;
    }

    public float getF() {
        return (float) value;
    }

    public int getInt() {
        return (int) Math.round(value);
    }

    public void set(double v) {
        v = Math.max(min, Math.min(max, v));
        if (step > 0) v = Math.round((v - min) / step) * step + min;
        value = Math.max(min, Math.min(max, v));
        text = format();
    }

    public float norm() {
        return (float) ((value - min) / (max - min));
    }

    /** Закешированное строковое значение (без аллокаций в кадре). */
    public String text() {
        return text;
    }

    private String format() {
        if (step >= 1) return Long.toString(Math.round(value));
        if (step >= 0.1) return String.format(Locale.ROOT, "%.1f", value);
        return String.format(Locale.ROOT, "%.2f", value);
    }

    @Override
    public int height() {
        return 22;
    }

    @Override
    public void save(JsonObject o) {
        o.addProperty(name, value);
    }

    @Override
    public void load(JsonObject o) {
        if (o.has(name)) {
            set(o.get(name).getAsDouble());
            anim.snap(norm());
        }
    }
}
