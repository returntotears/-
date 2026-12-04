package com.qwer.visuals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.qwer.visuals.QwerVisualsClient;
import com.qwer.visuals.gui.ClickGuiScreen;
import com.qwer.visuals.module.Module;
import com.qwer.visuals.module.ModuleManager;
import com.qwer.visuals.module.setting.Setting;
import com.qwer.visuals.util.ThemeManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Сохранение/загрузка модулей, настроек и ника в config/qwervisuals.json. */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Отображаемый ник (пустая строка = использовать ник сессии). */
    public static String nickname = "";

    private ConfigManager() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("qwervisuals.json");
    }

    public static String sessionName() {
        return MinecraftClient.getInstance().getSession().getUsername();
    }

    public static String displayName() {
        return (nickname != null && !nickname.isEmpty()) ? nickname : sessionName();
    }

    private static JsonObject saveTheme() {
        ThemeManager tm = ThemeManager.get();
        JsonObject o = new JsonObject();
        o.addProperty("preset", tm.getPreset().name());
        o.addProperty("hudStyle", tm.getHudStyle().name());
        o.addProperty("gradientSpeed", tm.getGradientSpeed());
        o.addProperty("backgroundAlpha", tm.getBackgroundAlpha());
        o.addProperty("cornerRadius", tm.getCornerRadius());
        o.addProperty("glowEnabled", tm.isGlowEnabled());
        o.addProperty("menuBlurEnabled", tm.isMenuBlurEnabled());
        return o;
    }

    private static void loadTheme(JsonObject o) {
        ThemeManager tm = ThemeManager.get();
        try {
            if (o.has("preset")) tm.setPreset(ThemeManager.ThemePreset.valueOf(o.get("preset").getAsString()));
        } catch (IllegalArgumentException ignored) {
        }
        try {
            if (o.has("hudStyle")) tm.setHudStyle(ThemeManager.HudStyle.valueOf(o.get("hudStyle").getAsString()));
        } catch (IllegalArgumentException ignored) {
        }
        if (o.has("gradientSpeed")) tm.setGradientSpeed(o.get("gradientSpeed").getAsFloat());
        if (o.has("backgroundAlpha")) tm.setBackgroundAlpha(o.get("backgroundAlpha").getAsFloat());
        if (o.has("cornerRadius")) tm.setCornerRadius(o.get("cornerRadius").getAsFloat());
        if (o.has("glowEnabled")) tm.setGlowEnabled(o.get("glowEnabled").getAsBoolean());
        if (o.has("menuBlurEnabled")) tm.setMenuBlurEnabled(o.get("menuBlurEnabled").getAsBoolean());
    }

    public static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) return;
            JsonElement el = JsonParser.parseString(Files.readString(f));
            if (!el.isJsonObject()) return;
            JsonObject root = el.getAsJsonObject();
            if (root.has("nickname")) nickname = root.get("nickname").getAsString();
            if (root.has("theme") && root.get("theme").isJsonObject()) loadTheme(root.getAsJsonObject("theme"));
            ClickGuiScreen.load(root);
            if (!root.has("modules")) return;
            JsonObject mods = root.getAsJsonObject("modules");
            List<Module> all = ModuleManager.all();
            for (int i = 0; i < all.size(); i++) {
                Module m = all.get(i);
                if (!mods.has(m.name)) continue;
                JsonObject o = mods.getAsJsonObject(m.name);
                if (o.has("enabled") && m.canToggle()) {
                    boolean en = o.get("enabled").getAsBoolean();
                    m.setEnabled(en);
                    m.enableAnim.snap(en ? 1f : 0f);
                }
                if (o.has("settings")) {
                    JsonObject st = o.getAsJsonObject("settings");
                    for (int k = 0; k < m.settings.size(); k++) {
                        try {
                            m.settings.get(k).load(st);
                        } catch (Exception ignored) {
                        }
                    }
                }
            }
        } catch (Exception e) {
            QwerVisualsClient.LOGGER.warn("Failed to load config", e);
        }
    }

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("nickname", nickname == null ? "" : nickname);
            root.add("theme", saveTheme());
            ClickGuiScreen.save(root);
            JsonObject mods = new JsonObject();
            List<Module> all = ModuleManager.all();
            for (int i = 0; i < all.size(); i++) {
                Module m = all.get(i);
                JsonObject o = new JsonObject();
                o.addProperty("enabled", m.isEnabled());
                JsonObject st = new JsonObject();
                for (int k = 0; k < m.settings.size(); k++) {
                    Setting s = m.settings.get(k);
                    s.save(st);
                }
                o.add("settings", st);
                mods.add(m.name, o);
            }
            root.add("modules", mods);
            Files.writeString(file(), GSON.toJson(root));
        } catch (Exception e) {
            QwerVisualsClient.LOGGER.warn("Failed to save config", e);
        }
    }
}
