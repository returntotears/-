package com.qwer.visuals.module;

import com.qwer.visuals.module.setting.Setting;
import com.qwer.visuals.util.Animation;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    public final String name;
    public final String description;
    public final Category category;
    public final List<Setting> settings = new ArrayList<>();

    private boolean enabled;
    public boolean expanded;

    // Анимации ClickGUI / HUD
    public final Animation hoverAnim = new Animation(0f);
    public final Animation enableAnim = new Animation(0f);
    public final Animation expandAnim = new Animation(0f);

    // Раскладка в ClickGUI (заполняется при отрисовке)
    public int gx, gy, gw, gh, guiSettingsH;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    protected <T extends Setting> T add(T s) {
        settings.add(s);
        return s;
    }

    public boolean canToggle() {
        return true;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean v) {
        if (enabled == v) return;
        enabled = v;
        enableAnim.set(v ? 1f : 0f);
        if (v) onEnable();
        else onDisable();
    }

    public void toggle() {
        if (canToggle()) setEnabled(!enabled);
    }

    public void toggleExpanded() {
        expanded = !expanded;
        expandAnim.set(expanded ? 1f : 0f);
    }

    public int settingsHeight() {
        int h = 6;
        for (int i = 0; i < settings.size(); i++) h += settings.get(i).height();
        return h;
    }

    public void onEnable() {}

    public void onDisable() {}

    public void onTick(MinecraftClient mc) {}
}
