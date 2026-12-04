package com.qwer.visuals.gui;

import com.google.gson.JsonObject;
import com.qwer.visuals.config.ConfigManager;
import com.qwer.visuals.module.Module;
import com.qwer.visuals.module.ModuleManager;
import com.qwer.visuals.module.impl.GlassStyleModule;
import com.qwer.visuals.module.setting.BoolSetting;
import com.qwer.visuals.module.setting.ModeSetting;
import com.qwer.visuals.module.setting.NumberSetting;
import com.qwer.visuals.module.setting.Setting;
import com.qwer.visuals.util.Animation;
import com.qwer.visuals.util.FrameSync;
import com.qwer.visuals.util.Glass;
import com.qwer.visuals.util.Render2D;
import com.qwer.visuals.util.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;

/** ClickGUI Qwer Visuals: 6 вкладок, поиск, анимации через FrameSync, тема из ThemeManager. */
public final class ClickGuiScreen extends Screen {
    private enum Tab {
        HUD("HUD"), VISUALS("VISUALS"), VIEWMODEL("VIEWMODEL"), COSMETICS("COSMETICS"), MISC("MISC"), THEME("THEME");

        final String title;

        Tab(String title) {
            this.title = title;
        }
    }

    private static final int PAD = 8, TOP = 34, FOOT = 18, MOD_H = 22, GAP = 4, COLGAP = 6;
    private static final int PREVIEW_W = 140, SW_H = 28, TAB_H = 18;
    private static final float OPEN_TIME = 0.22f, SAT = 0.6f;
    private static final String EDIT_LABEL = "Редактор HUD";
    private static final String HINT = "ЛКМ — вкл/выкл   ·   ПКМ — настройки   ·   Right Shift — закрыть";

    private static final Tab[] TABS = Tab.values();
    private static final ThemeManager.ThemePreset[] PRESETS = ThemeManager.ThemePreset.values();
    private static final ThemeManager.HudStyle[] STYLES = ThemeManager.HudStyle.values();
    private static final String[] STYLE_NAMES = {"Liquid Glass", "Obsidian"};
    private static final String[] PRESET_NAMES = new String[PRESETS.length];
    private static final int[] SW_TOP = new int[PRESETS.length];
    private static final int[] SW_BOT = new int[PRESETS.length];
    private static final int HUE_N = 96;
    private static final int[] HUE = new int[HUE_N];

    static {
        for (int i = 0; i < PRESETS.length; i++) {
            StringBuilder sb = new StringBuilder();
            boolean up = true;
            String n = PRESETS[i].name();
            for (int k = 0; k < n.length(); k++) {
                char c = n.charAt(k);
                if (c == '_') {
                    sb.append(' ');
                    up = true;
                } else {
                    sb.append(up ? c : Character.toLowerCase(c));
                    up = false;
                }
            }
            PRESET_NAMES[i] = sb.toString();
            SW_TOP[i] = 0xFF000000 | PRESETS[i].from;
            SW_BOT[i] = 0xFF000000 | PRESETS[i].to;
        }
        for (int i = 0; i < HUE_N; i++) HUE[i] = 0xFF000000 | hsv(i / (float) HUE_N);
    }

    // ------------------------------------------------------------ module state (бинд / цвет)

    private static final class ModState {
        final Module module;
        int key = -1;
        String keyName = "NONE";
        boolean hasColor;
        float hue;
        int color;
        boolean down;
        final Animation bindAnim = new Animation(0f);
        // раскладка строк "Color" и "Bind" (заполняется при отрисовке)
        int hx, hy, hw, bx, by, bw;
        boolean extraLaid;

        ModState(Module module) {
            this.module = module;
        }
    }

    private static final IdentityHashMap<Module, ModState> STATES = new IdentityHashMap<>();
    private static final ArrayList<ModState> BOUND = new ArrayList<>();

    private static ModState state(Module m) {
        ModState s = STATES.get(m);
        if (s == null) {
            s = new ModState(m);
            STATES.put(m, s);
        }
        return s;
    }

    private static void setKey(ModState s, int key) {
        s.key = key;
        s.keyName = keyName(key);
        if (key >= 0) {
            if (!BOUND.contains(s)) BOUND.add(s);
        } else {
            BOUND.remove(s);
        }
    }

    /** Кастомный цвет модуля (RGB) или -1, если используется цвет темы. */
    public static int customColor(Module m) {
        ModState s = STATES.get(m);
        return s != null && s.hasColor ? s.color : -1;
    }

    /** Вызывать из ClientTickEvents (QwerVisualsClient.onTick): переключает модули по биндам. */
    public static void tickBinds(MinecraftClient mc) {
        if (mc.currentScreen != null || BOUND.isEmpty()) return;
        long handle = mc.getWindow().getHandle();
        for (int i = 0; i < BOUND.size(); i++) {
            ModState s = BOUND.get(i);
            boolean d = GLFW.glfwGetKey(handle, s.key) == GLFW.GLFW_PRESS;
            if (d && !s.down) s.module.toggle();
            s.down = d;
        }
    }

    /** Сохранение биндов и цветов модулей (вызывать из ConfigManager.save). */
    public static void save(JsonObject root) {
        JsonObject o = new JsonObject();
        for (ModState s : STATES.values()) {
            if (s.key < 0 && !s.hasColor) continue;
            JsonObject e = new JsonObject();
            e.addProperty("key", s.key);
            e.addProperty("hue", s.hue);
            e.addProperty("color", s.hasColor ? s.color : -1);
            o.add(s.module.name, e);
        }
        root.add("clickgui", o);
    }

    /** Загрузка биндов и цветов модулей (вызывать из ConfigManager.load). */
    public static void load(JsonObject root) {
        if (!root.has("clickgui") || !root.get("clickgui").isJsonObject()) return;
        JsonObject o = root.getAsJsonObject("clickgui");
        List<Module> all = ModuleManager.all();
        for (int i = 0; i < all.size(); i++) {
            Module m = all.get(i);
            if (!o.has(m.name) || !o.get(m.name).isJsonObject()) continue;
            JsonObject e = o.getAsJsonObject(m.name);
            ModState s = state(m);
            if (e.has("key")) setKey(s, e.get("key").getAsInt());
            if (e.has("hue")) s.hue = e.get("hue").getAsFloat();
            if (e.has("color")) {
                int c = e.get("color").getAsInt();
                s.hasColor = c >= 0;
                s.color = c >= 0 ? c : 0;
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private static int hsv(float h) {
        float hh = (h - (float) Math.floor(h)) * 6f;
        int i = (int) hh;
        float f = hh - i;
        float p = 1f - SAT, q = 1f - SAT * f, t = 1f - SAT * (1f - f);
        float r, gr, b;
        switch (i) {
            case 0 -> { r = 1f; gr = t; b = p; }
            case 1 -> { r = q; gr = 1f; b = p; }
            case 2 -> { r = p; gr = 1f; b = t; }
            case 3 -> { r = p; gr = q; b = 1f; }
            case 4 -> { r = t; gr = p; b = 1f; }
            default -> { r = 1f; gr = p; b = q; }
        }
        return ((int) (r * 255f) << 16) | ((int) (gr * 255f) << 8) | (int) (b * 255f);
    }

    private static String keyName(int key) {
        if (key < 0) return "NONE";
        String s = switch (key) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_ENTER -> "ENTER";
            case GLFW.GLFW_KEY_UP -> "UP";
            case GLFW.GLFW_KEY_DOWN -> "DOWN";
            case GLFW.GLFW_KEY_LEFT -> "LEFT";
            case GLFW.GLFW_KEY_RIGHT -> "RIGHT";
            case GLFW.GLFW_KEY_INSERT -> "INSERT";
            case GLFW.GLFW_KEY_HOME -> "HOME";
            case GLFW.GLFW_KEY_END -> "END";
            case GLFW.GLFW_KEY_PAGE_UP -> "PGUP";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "PGDN";
            default -> null;
        };
        if (s != null) return s;
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F12) return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        String n = GLFW.glfwGetKeyName(key, 0);
        return n != null ? n.toUpperCase(Locale.ROOT) : "KEY" + key;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static Animation[] anims(int n) {
        Animation[] a = new Animation[n];
        for (int i = 0; i < n; i++) a[i] = new Animation(0f);
        return a;
    }

    private static int extraH(Module m) {
        return 28 + (m.canToggle() ? 16 : 0);
    }

    private static int tabOf(Module m) {
        String cn = m.category.name();
        for (int i = 0; i < TABS.length; i++) if (TABS[i].name().equals(cn)) return i;
        if (cn.equals("RENDER")) return Tab.VISUALS.ordinal();
        return Tab.MISC.ordinal();
    }

    // ------------------------------------------------------------------ state

    private static int tabIdx = 0;

    private final Screen parent;

    private Module[] all = new Module[0];
    private Module[] scratch = new Module[0];
    private Module[][] byTab = new Module[TABS.length][];
    private Module[] shown = new Module[0];
    private int shownN;

    private final int[] tabW = new int[TABS.length];
    private final int[] tabX = new int[TABS.length];
    private final Animation[] tabHover = anims(TABS.length);
    private final Animation[] tabAct = anims(TABS.length);
    private final Animation searchHover = new Animation(0f);

    // тема: раскладка и анимации
    private final int[] swX = new int[PRESETS.length], swY = new int[PRESETS.length];
    private final Animation[] swSel = anims(PRESETS.length), swHov = anims(PRESETS.length);
    private final int[] styX = new int[2];
    private final Animation[] styAnim = anims(2), styHov = anims(2);
    private final int[] slY = new int[3];
    private final Animation[] slAnim = anims(3);
    private final int[] tgY = new int[2];
    private final Animation[] tgAnim = anims(2);
    private final String[] themeText = new String[3];
    private int swW, styY, styW, slX, slW, tgX, tgW;

    // геометрия окна (заполняется в render)
    private int wx, wy, ww, wh, vx, vy, vw, vh;
    private int tabY, searchX, searchW;

    // анимации через FrameSync
    private double lastT;
    private float openP, scroll, scrollTarget, maxScroll;
    private boolean closing;

    private String query = "";
    private int queryW;
    private final StringBuilder qb = new StringBuilder();

    private int themeAccent, cr;
    private final int[] colY = new int[2];

    private final Animation editHover = new Animation(0f);
    private int editX, editY, editW;
    private Module hovered;
    private NumberSetting dragNumber;
    private ModState dragHue, bindListen;
    private int dragTheme = -1;

    public ClickGuiScreen(Screen parent) {
        super(Text.literal("Qwer Visuals"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        List<Module> l = ModuleManager.all();
        all = l.toArray(new Module[0]);
        scratch = new Module[all.length];
        int[] cnt = new int[TABS.length];
        for (int i = 0; i < all.length; i++) cnt[tabOf(all[i])]++;
        for (int t = 0; t < TABS.length; t++) byTab[t] = new Module[cnt[t]];
        java.util.Arrays.fill(cnt, 0);
        for (int i = 0; i < all.length; i++) {
            int t = tabOf(all[i]);
            byTab[t][cnt[t]++] = all[i];
        }
        for (int i = 0; i < TABS.length; i++) tabW[i] = Render2D.width(TABS[i].title) + 14;
        refreshThemeText();
        qb.setLength(0);
        query = "";
        queryW = 0;
        lastT = FrameSync.time();
        openP = 0f;
        closing = false;
        scroll = 0f;
        scrollTarget = 0f;
        bindListen = null;
        dragHue = null;
        dragNumber = null;
        dragTheme = -1;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        if (parent == null && ThemeManager.get().isMenuBlurEnabled() && client != null && client.world != null) {
            super.renderBackground(context, mouseX, mouseY, deltaTicks);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        closing = true;
        bindListen = null;
        dragHue = null;
        dragNumber = null;
        dragTheme = -1;
    }

    @Override
    public void tick() {
        if (closing && openP <= 0f && client != null && client.currentScreen == this) client.setScreen(parent);
    }

    @Override
    public void removed() {
        ConfigManager.save();
        super.removed();
    }

    private void refreshThemeText() {
        ThemeManager tm = ThemeManager.get();
        themeText[0] = String.format(Locale.ROOT, "%.1f", tm.getGradientSpeed());
        themeText[1] = Math.round(tm.getBackgroundAlpha() * 100f) + "%";
        themeText[2] = Integer.toString(Math.round(tm.getCornerRadius()));
    }

    private void selectTab(int i) {
        tabIdx = i;
        scroll = 0f;
        scrollTarget = 0f;
    }

    private void setQuery() {
        query = qb.toString();
        queryW = Render2D.width(query);
        scroll = 0f;
        scrollTarget = 0f;
    }

    private boolean inVp(int mx, int my) {
        return inside(mx, my, vx, vy, vw, vh);
    }

    // ----------------------------------------------------------------- render

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        GlassStyleModule gs = ModuleManager.glass;
        Animation.instant = !gs.animations();
        Glass.sync(gs);
        ThemeManager tm = ThemeManager.get();
        Render2D.alpha = 1f;

        if (parent != null) {
            parent.render(g, -10000, -10000, delta);
            Render2D.alpha = 1f;
            Glass.sync(gs);
        }

        double now = FrameSync.time();
        float dt = (float) (now - lastT);
        lastT = now;
        if (dt < 0f) dt = 0f;
        else if (dt > 0.1f) dt = 0.1f;
        if (Animation.instant) {
            openP = closing ? 0f : 1f;
        } else {
            openP += (closing ? -dt : dt) / OPEN_TIME;
            openP = openP < 0f ? 0f : Math.min(openP, 1f);
        }
        float e = FrameSync.smoothstep(openP);
        scroll += (scrollTarget - scroll) * (1f - (float) Math.exp(-18f * dt));
        if (Math.abs(scrollTarget - scroll) < 0.05f) scroll = scrollTarget;

        themeAccent = tm.getAnimatedColor(0, 255) & 0xFFFFFF;
        Glass.accent = themeAccent;
        cr = Math.min(Math.round(tm.getCornerRadius()), 8);

        int dim = (int) (gs.dim() * 255f * e);
        if (dim > 0) g.fill(0, 0, width, height, dim << 24);
        g.fillGradient(0, 0, width, height / 2, Render2D.argb((int) (0x30 * e), themeAccent), Render2D.argb(0, themeAccent));

        ww = Math.min(width - 12, 470);
        wh = Math.min(height - 12, 290);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2 + Math.round((1f - e) * 16f);
        Render2D.alpha = e;
        hovered = null;

        Glass.panel(g, wx, wy, ww, wh, 10);

        renderTopBar(g, mx, my);
        g.fill(wx + PAD, wy + TOP - 3, wx + ww - PAD, wy + TOP - 2, Render2D.a(0x30FFFFFF));

        vx = wx + PAD;
        vy = wy + TOP;
        vw = ww - 2 * PAD;
        vh = wh - TOP - FOOT - 2;

        renderContent(g, mx, my, e);

        // подсказка
        int fy = wy + wh - FOOT + 2;
        editW = Render2D.width(EDIT_LABEL) + 16;
        editX = wx + ww - PAD - editW;
        editY = wy + wh - FOOT + 1;
        boolean editIdle = dragNumber == null && dragHue == null && dragTheme < 0;
        editHover.set(editIdle && inside(mx, my, editX, editY, editW, 14) ? 1f : 0f);
        Glass.capsule(g, editX, editY, editW, 14, 7, editHover.update(16f), 0f);
        Render2D.text(g, EDIT_LABEL, editX + 8, editY + 3, 0xFFFFFFFF, true);
        g.enableScissor(wx + PAD, fy, editX - 6, fy + 12);
        Render2D.text(g, hovered != null ? hovered.description : HINT, wx + PAD + 2, fy + 1, 0xFFC8D8EA, true);
        g.disableScissor();

        Render2D.alpha = 1f;
    }

    private void renderTopBar(DrawContext g, int mx, int my) {
        tabY = wy + 8;
        boolean idle = dragNumber == null && dragHue == null && dragTheme < 0;
        int tx = wx + PAD;
        for (int i = 0; i < TABS.length; i++) {
            tabX[i] = tx;
            boolean hov = idle && inside(mx, my, tx, tabY, tabW[i], TAB_H);
            tabHover[i].set(hov ? 1f : 0f);
            tabAct[i].set(i == tabIdx ? 1f : 0f);
            float hv = tabHover[i].update(16f);
            float act = tabAct[i].update(14f);
            Glass.capsule(g, tx, tabY, tabW[i], TAB_H, 9, hv, act);
            Render2D.text(g, TABS[i].title, tx + 7, tabY + 5, Render2D.lerp(0xFFC4D4E6, 0xFFFFFFFF, Math.max(act, hv)), true);
            tx += tabW[i] + 4;
        }

        searchW = Math.max(56, Math.min(120, wx + ww - PAD - tx - 2));
        searchX = wx + ww - PAD - searchW;
        searchHover.set(idle && inside(mx, my, searchX, tabY, searchW, TAB_H) ? 1f : 0f);
        float sh = searchHover.update(16f);
        Glass.capsule(g, searchX, tabY, searchW, TAB_H, 9, sh, query.isEmpty() ? 0f : 0.35f);
        g.enableScissor(searchX + 6, tabY, searchX + searchW - 6, tabY + TAB_H);
        if (query.isEmpty()) {
            Render2D.text(g, "Поиск...", searchX + 8, tabY + 5, 0x99FFFFFF, true);
        } else {
            int avail = searchW - 18;
            int off = queryW > avail ? avail - queryW : 0;
            Render2D.text(g, query, searchX + 8 + off, tabY + 5, 0xFFFFFFFF, true);
            if (((long) (lastT * 2.0) & 1L) == 0L) {
                g.fill(searchX + 9 + off + queryW, tabY + 4, searchX + 10 + off + queryW, tabY + TAB_H - 4, Render2D.a(0xFFFFFFFF));
            }
        }
        g.disableScissor();
    }

    private static boolean containsIgnoreCase(String s, String q) {
        int ql = q.length();
        for (int i = 0, n = s.length() - ql; i <= n; i++) if (s.regionMatches(true, i, q, 0, ql)) return true;
        return false;
    }

    private void renderContent(DrawContext g, int mx, int my, float e) {
        boolean searching = !query.isEmpty();
        boolean cosmetics = !searching && tabIdx == Tab.COSMETICS.ordinal();
        boolean theme = !searching && tabIdx == Tab.THEME.ordinal();
        boolean idle = dragNumber == null && dragHue == null && dragTheme < 0;

        if (searching) {
            int n = 0;
            for (int i = 0; i < all.length; i++) if (containsIgnoreCase(all[i].name, query)) scratch[n++] = all[i];
            shown = scratch;
            shownN = n;
        } else {
            shown = byTab[tabIdx];
            shownN = shown.length;
        }

        int listW = vw;
        if (cosmetics) {
            listW = vw - PREVIEW_W - 8;
            renderPreview(g, mx, my, e);
        }

        g.enableScissor(vx - 2, vy, vx + listW + 2, vy + vh);
        int cy = vy - Math.round(scroll);
        if (theme) cy += renderTheme(g, vx, cy, listW, mx, my, idle);
        if (shownN > 0) {
            cy = renderModules(g, shown, shownN, vx, cy, listW, mx, my, idle);
        } else if (!theme) {
            Render2D.textC(g, searching ? "Ничего не найдено" : "Модулей пока нет", vx + listW / 2, vy + vh / 2 - 4, 0x99FFFFFF, true);
        }
        g.disableScissor();

        int contentH = cy + Math.round(scroll) - vy;
        maxScroll = Math.max(0, contentH - vh + 2);
        if (scrollTarget > maxScroll) scrollTarget = maxScroll;
        if (scrollTarget < 0f) scrollTarget = 0f;
        if (scroll > maxScroll) scroll = maxScroll;

        // индикатор скролла
        if (maxScroll > 1f) {
            int trackH = vh - 4;
            int barH = Math.max(12, Math.round(trackH * vh / (float) (vh + maxScroll)));
            int by = vy + 2 + Math.round((trackH - barH) * (scroll / maxScroll));
            int bx = vx + listW + 2;
            Render2D.rounded(g, bx, by, 2, barH, 1, Render2D.argb(0xB0, themeAccent), Render2D.argb(0x70, themeAccent));
        }
    }

    private void renderPreview(DrawContext g, int mx, int my, float e) {
        int px = vx + vw - PREVIEW_W, py = vy, pw = PREVIEW_W, ph = vh;
        Glass.panel(g, px, py, pw, ph, 10);
        Render2D.textC(g, "PREVIEW", px + pw / 2, py + 6, 0xFFE6F0FF, true);
        g.fill(px + 8, py + 17, px + pw - 8, py + 18, Render2D.a(0x30FFFFFF));
        if (client != null && client.player != null && e > 0.7f) {
            int size = Math.max(16, (int) ((ph - 30) * 0.43f));
            InventoryScreen.drawEntity(g, px + 6, py + 22, px + pw - 6, py + ph - 8, size, 0.0625f, mx, my, client.player);
        }
    }

    // ------------------------------------------------------------ module cards

    private int renderModules(DrawContext g, Module[] mods, int n, int x, int y, int w, int mx, int my, boolean idle) {
        int cols = w >= 300 ? 2 : 1;
        int cw = (w - (cols - 1) * COLGAP) / cols;
        colY[0] = y;
        colY[1] = y;
        for (int i = 0; i < n; i++) {
            int c = i % cols;
            int h = drawCard(g, mods[i], x + c * (cw + COLGAP), colY[c], cw, mx, my, idle);
            colY[c] += h + GAP;
        }
        return Math.max(colY[0], colY[1]);
    }

    private int drawCard(DrawContext g, Module m, int x, int y, int w, int mx, int my, boolean idle) {
        ModState s = state(m);
        float ex = m.expandAnim.update(13f);
        m.guiSettingsH = Math.round((m.settingsHeight() + extraH(m)) * ex);
        m.gx = x;
        m.gy = y;
        m.gw = w;
        m.gh = MOD_H;
        int sh = m.guiSettingsH;
        int total = MOD_H + sh;

        boolean hov = idle && inVp(mx, my) && inside(mx, my, x, y, w, MOD_H);
        if (hov) hovered = m;
        m.hoverAnim.set(hov ? 1f : 0f);
        float hv = m.hoverAnim.update(16f);
        m.enableAnim.set(m.isEnabled() ? 1f : 0f);
        float en = m.enableAnim.update(14f);

        if (y + total < vy || y > vy + vh) {
            for (int k = 0; k < m.settings.size(); k++) m.settings.get(k).laidOut = false;
            s.extraLaid = false;
            return total;
        }

        int prev = Glass.accent;
        Glass.accent = s.hasColor ? s.color : themeAccent;

        Glass.capsule(g, x, y, w, MOD_H, 8, hv, en);
        Render2D.text(g, m.name, x + 8, y + 7, Render2D.lerp(0xFFD6E2F0, 0xFFFFFFFF, Math.max(en, hv)), true);
        int dx = x + w - 14, dy = y + MOD_H / 2 - 1;
        int dc = Render2D.a(0xB0FFFFFF);
        g.fill(dx, dy, dx + 2, dy + 2, dc);
        g.fill(dx + 4, dy, dx + 6, dy + 2, dc);
        g.fill(dx + 8, dy, dx + 10, dy + 2, dc);
        if (s.key >= 0) {
            Render2D.text(g, s.keyName, dx - 6 - Render2D.width(s.keyName), y + 7, 0x99FFFFFF, true);
        }

        if (sh > 0) {
            renderSettings(g, m, s, mx, my, y + MOD_H, sh);
        } else {
            for (int k = 0; k < m.settings.size(); k++) m.settings.get(k).laidOut = false;
            s.extraLaid = false;
        }
        Glass.accent = prev;
        return total;
    }

    private void renderSettings(DrawContext g, Module m, ModState s, int mx, int my, int topY, int sh) {
        int bx = m.gx + 3, bw = m.gw - 6;
        Render2D.rounded(g, bx, topY, bw, sh, Math.min(cr, 6), 0x34101826, 0x1C000000);
        g.enableScissor(bx, topY, bx + bw, topY + sh);
        int sy = topY + 4;
        for (int i = 0; i < m.settings.size(); i++) {
            Setting st = m.settings.get(i);
            st.rx = m.gx + 8;
            st.ry = sy;
            st.rw = m.gw - 16;
            st.rh = st.height();
            st.laidOut = true;
            if (st instanceof BoolSetting b) drawBool(g, b);
            else if (st instanceof ModeSetting ms) drawMode(g, ms, mx, my);
            else if (st instanceof NumberSetting n) drawNumber(g, n);
            sy += st.rh;
        }

        // цвет модуля
        int rx = m.gx + 8, rw = m.gw - 16;
        Render2D.text(g, "Color", rx, sy + 1, 0xFFEAF2FF, true);
        String cl = s.hasColor ? "Custom" : "Theme";
        Render2D.text(g, cl, rx + rw - Render2D.width(cl), sy + 1, s.hasColor ? (0xFF000000 | s.color) : 0x99FFFFFF, true);
        s.hx = rx;
        s.hy = sy + 12;
        s.hw = rw;
        for (int px = 0; px < rw; px += 3) {
            int w2 = Math.min(3, rw - px);
            g.fill(rx + px, s.hy, rx + px + w2, s.hy + 8, Render2D.a(HUE[px * HUE_N / rw]));
        }
        Render2D.border(g, rx, s.hy, rw, 8, 2, 0x66FFFFFF);
        if (s.hasColor) {
            int kx = Math.max(rx, Math.min(rx + rw - 6, rx + Math.round(s.hue * rw) - 3));
            Render2D.rounded(g, kx, s.hy - 2, 6, 12, 3, 0xFFFFFFFF, 0xFFDCE8F5);
            Render2D.border(g, kx, s.hy - 2, 6, 12, 3, 0x55000000);
        }
        sy += 28;

        // бинд клавиши
        if (m.canToggle()) {
            boolean listening = bindListen == s;
            String label = listening ? "..." : s.keyName;
            int tw = Render2D.width(label) + 12;
            s.bw = tw;
            s.bx = rx + rw - tw;
            s.by = sy + 1;
            boolean hov = inVp(mx, my) && inside(mx, my, s.bx, s.by, tw, 13);
            s.bindAnim.set(hov || listening ? 1f : 0f);
            float hv = s.bindAnim.update(16f);
            Render2D.text(g, "Bind", rx, sy + 4, 0xFFEAF2FF, true);
            Glass.capsule(g, s.bx, s.by, tw, 13, 6, hv, listening ? 1f : 0f);
            Render2D.text(g, label, s.bx + 6, s.by + 3, 0xFFFFFFFF, true);
        }
        s.extraLaid = true;
        g.disableScissor();
    }

    private void drawBool(DrawContext g, BoolSetting b) {
        b.anim.set(b.get() ? 1f : 0f);
        float p = b.anim.update(16f);
        Render2D.text(g, b.name, b.rx, b.ry + 4, 0xFFEAF2FF, true);
        drawSwitch(g, b.rx + b.rw - 20, b.ry + 3, p);
    }

    private void drawSwitch(DrawContext g, int tx, int ty, float p) {
        int tw = 20, th = 10;
        int col = Render2D.lerp(0x48FFFFFF, Render2D.argb(0xE6, Glass.accent), p);
        Render2D.rounded(g, tx, ty, tw, th, 5, col, col);
        Render2D.border(g, tx, ty, tw, th, 5, 0x66FFFFFF);
        int kx = tx + 1 + Math.round(p * (tw - th));
        Render2D.rounded(g, kx, ty + 1, th - 2, th - 2, 4, 0xFFFFFFFF, 0xFFDCE8F5);
    }

    private void drawMode(DrawContext g, ModeSetting ms, int mx, int my) {
        ms.anim.set(inVp(mx, my) && inside(mx, my, ms.rx, ms.ry, ms.rw, ms.rh) ? 1f : 0f);
        float hv = ms.anim.update(16f);
        Render2D.text(g, ms.name, ms.rx, ms.ry + 4, 0xFFEAF2FF, true);
        String v = ms.get();
        int tw = Render2D.width(v) + 10;
        int cx = ms.rx + ms.rw - tw;
        Glass.capsule(g, cx, ms.ry + 1, tw, 13, 6, hv, 0f);
        Render2D.text(g, v, cx + 5, ms.ry + 4, 0xFFFFFFFF, true);
    }

    private void drawNumber(DrawContext g, NumberSetting n) {
        n.anim.set(n.norm());
        float p = n.anim.update(16f);
        Render2D.text(g, n.name, n.rx, n.ry + 1, 0xFFEAF2FF, true);
        String v = n.text();
        Render2D.text(g, v, n.rx + n.rw - Render2D.width(v), n.ry + 1, 0xFFFFFFFF, true);
        drawTrack(g, n.rx, n.ry + 13, n.rw, p);
    }

    private void drawTrack(DrawContext g, int x, int ty, int w, float p) {
        Render2D.rounded(g, x, ty, w, 4, 2, 0x48FFFFFF, 0x30FFFFFF);
        int fw = Math.max(4, Math.round(p * w));
        Render2D.rounded(g, x, ty, fw, 4, 2, Render2D.argb(0xF2, Glass.accent), Render2D.argb(0xB4, Glass.accent));
        int kx = Math.max(x, Math.min(x + w - 8, x + Math.round(p * w) - 4));
        Render2D.rounded(g, kx, ty - 2, 8, 8, 4, 0xFFFFFFFF, 0xFFDCE8F5);
        Render2D.border(g, kx, ty - 2, 8, 8, 4, 0x55000000);
    }

    // -------------------------------------------------------------- THEME tab

    private int renderTheme(DrawContext g, int x, int y, int w, int mx, int my, boolean idle) {
        ThemeManager tm = ThemeManager.get();
        boolean glow = tm.isGlowEnabled();
        int cy = y;

        Render2D.text(g, "PRESET", x + 2, cy, 0xFFBBD0E8, true);
        cy += 12;
        int cols = 5;
        int sw = (w - (cols - 1) * 6) / cols;
        swW = sw;
        for (int i = 0; i < PRESETS.length; i++) {
            int px = x + (i % cols) * (sw + 6);
            int py = cy + (i / cols) * (SW_H + 16);
            swX[i] = px;
            swY[i] = py;
            swSel[i].set(tm.getPreset() == PRESETS[i] ? 1f : 0f);
            float a = swSel[i].update(14f);
            swHov[i].set(idle && inVp(mx, my) && inside(mx, my, px, py, sw, SW_H) ? 1f : 0f);
            float hv = swHov[i].update(16f);
            if (glow && a > 0.01f) {
                Render2D.rounded(g, px - 2, py - 2, sw + 4, SW_H + 4, cr + 2, Render2D.mulAlpha(tm.getAnimatedColor(i, 0x50), a), Render2D.mulAlpha(tm.getAnimatedColor(i + 3, 0x28), a));
            }
            Render2D.rounded(g, px, py, sw, SW_H, cr, SW_TOP[i], SW_BOT[i]);
            int bc = Render2D.lerp(Render2D.lerp(0x44FFFFFF, 0xAAFFFFFF, hv), glow ? tm.getAnimatedColor(i, 255) : 0xFFFFFFFF, a);
            Render2D.border(g, px, py, sw, SW_H, cr, bc);
            Render2D.textC(g, PRESET_NAMES[i], px + sw / 2, py + SW_H + 3, Render2D.lerp(0xFFB4C6DA, 0xFFFFFFFF, Math.max(a, hv)), true);
        }
        cy += 2 * (SW_H + 16) + 2;

        Render2D.text(g, "HUD STYLE", x + 2, cy, 0xFFBBD0E8, true);
        cy += 12;
        int bw = (w - 6) / 2;
        styY = cy;
        styW = bw;
        for (int i = 0; i < 2; i++) {
            int bx = x + i * (bw + 6);
            styX[i] = bx;
            styAnim[i].set(tm.getHudStyle() == STYLES[i] ? 1f : 0f);
            float a = styAnim[i].update(14f);
            styHov[i].set(idle && inVp(mx, my) && inside(mx, my, bx, cy, bw, 20) ? 1f : 0f);
            float hv = styHov[i].update(16f);
            Glass.capsule(g, bx, cy, bw, 20, 10, hv, a);
            Render2D.textC(g, STYLE_NAMES[i], bx + bw / 2, cy + 6, 0xFFFFFFFF, true);
        }
        cy += 28;

        slX = x;
        slW = w;
        slY[0] = cy;
        drawThemeSlider(g, 0, "Gradient speed", x, cy, w, tm.getGradientSpeed() / 4f);
        cy += 26;
        slY[1] = cy;
        drawThemeSlider(g, 1, "Background alpha", x, cy, w, tm.getBackgroundAlpha());
        cy += 26;
        slY[2] = cy;
        drawThemeSlider(g, 2, "Corner radius", x, cy, w, tm.getCornerRadius() / 10f);
        cy += 26;

        tgX = x;
        tgW = w;
        tgY[0] = cy;
        drawThemeToggle(g, 0, "Glow", tm.isGlowEnabled(), x, cy, w);
        cy += 20;
        tgY[1] = cy;
        drawThemeToggle(g, 1, "Menu blur", tm.isMenuBlurEnabled(), x, cy, w);
        cy += 24;
        return cy - y;
    }

    private void drawThemeSlider(DrawContext g, int i, String label, int x, int y, int w, float norm) {
        slAnim[i].set(norm);
        float p = slAnim[i].update(16f);
        Render2D.text(g, label, x + 2, y + 1, 0xFFEAF2FF, true);
        Render2D.text(g, themeText[i], x + w - 2 - Render2D.width(themeText[i]), y + 1, 0xFFFFFFFF, true);
        drawTrack(g, x + 2, y + 13, w - 4, p);
    }

    private void drawThemeToggle(DrawContext g, int i, String label, boolean on, int x, int y, int w) {
        tgAnim[i].set(on ? 1f : 0f);
        float p = tgAnim[i].update(16f);
        Render2D.text(g, label, x + 2, y + 4, 0xFFEAF2FF, true);
        drawSwitch(g, x + w - 22, y + 3, p);
    }

    private boolean themeClick(int mx, int my, int b) {
        if (b != 0) return false;
        ThemeManager tm = ThemeManager.get();
        for (int i = 0; i < PRESETS.length; i++) {
            if (inside(mx, my, swX[i], swY[i], swW, SW_H)) {
                tm.setPreset(PRESETS[i]);
                ConfigManager.save();
                return true;
            }
        }
        for (int i = 0; i < 2; i++) {
            if (inside(mx, my, styX[i], styY, styW, 20)) {
                tm.setHudStyle(STYLES[i]);
                ConfigManager.save();
                return true;
            }
        }
        for (int i = 0; i < 3; i++) {
            if (inside(mx, my, slX, slY[i], slW, 24)) {
                dragTheme = i;
                updateThemeSlider(mx);
                return true;
            }
        }
        if (inside(mx, my, tgX, tgY[0], tgW, 18)) {
            tm.setGlowEnabled(!tm.isGlowEnabled());
            ConfigManager.save();
            return true;
        }
        if (inside(mx, my, tgX, tgY[1], tgW, 18)) {
            tm.setMenuBlurEnabled(!tm.isMenuBlurEnabled());
            ConfigManager.save();
            return true;
        }
        return false;
    }

    private void updateThemeSlider(int mx) {
        ThemeManager tm = ThemeManager.get();
        float t = Math.max(0f, Math.min(1f, (mx - (slX + 2)) / (float) Math.max(1, slW - 4)));
        switch (dragTheme) {
            case 0 -> tm.setGradientSpeed(Math.round(t * 40f) / 10f);
            case 1 -> tm.setBackgroundAlpha(Math.round(t * 20f) / 20f);
            case 2 -> tm.setCornerRadius(Math.round(t * 10f));
            default -> {
            }
        }
        refreshThemeText();
    }

    // ------------------------------------------------------------------ input

    private void updateSlider(int mx) {
        NumberSetting n = dragNumber;
        if (n == null || n.rw <= 0) return;
        double t = Math.max(0.0, Math.min(1.0, (mx - n.rx) / (double) n.rw));
        n.set(n.min + t * (n.max - n.min));
    }

    private void updateHue(int mx) {
        ModState s = dragHue;
        if (s == null || s.hw <= 0) return;
        s.hue = Math.max(0f, Math.min(0.999f, (mx - s.hx) / (float) s.hw));
        s.color = hsv(s.hue);
        s.hasColor = true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing) return true;
        int mx = (int) click.x(), my = (int) click.y();
        int b = click.button();
        if (!inside(mx, my, wx, wy, ww, wh)) return super.mouseClicked(click, doubled);
        bindListen = null;

        if (my < wy + TOP - 3) {
            if (b == 0) {
                for (int i = 0; i < TABS.length; i++) {
                    if (inside(mx, my, tabX[i], tabY, tabW[i], TAB_H)) {
                        selectTab(i);
                        return true;
                    }
                }
            }
            if (inside(mx, my, searchX, tabY, searchW, TAB_H) && b == 1 && !query.isEmpty()) {
                qb.setLength(0);
                setQuery();
            }
            return true;
        }
        if (b == 0 && inside(mx, my, editX, editY, editW, 14)) {
            if (client != null) client.setScreen(new HudEditorScreen(this));
            return true;
        }
        if (!inVp(mx, my)) return true;

        boolean searching = !query.isEmpty();
        if (!searching && tabIdx == Tab.THEME.ordinal() && themeClick(mx, my, b)) return true;

        int listW = (!searching && tabIdx == Tab.COSMETICS.ordinal()) ? vw - PREVIEW_W - 8 : vw;
        if (mx >= vx + listW + 2) return true;

        for (int k = 0; k < shownN; k++) {
            Module m = shown[k];
            ModState s = state(m);
            if (inside(mx, my, m.gx, m.gy, m.gw, MOD_H)) {
                if (b == 0) {
                    if (m.canToggle()) {
                        m.toggle();
                        ConfigManager.save();
                    } else {
                        m.toggleExpanded();
                    }
                } else if (b == 1) {
                    m.toggleExpanded();
                }
                return true;
            }
            if (m.expanded && m.expandAnim.get() > 0.7f) {
                for (int si = 0; si < m.settings.size(); si++) {
                    Setting st = m.settings.get(si);
                    if (st.laidOut && inside(mx, my, st.rx, st.ry, st.rw, st.rh)) {
                        settingClick(st, b, mx);
                        return true;
                    }
                }
                if (s.extraLaid) {
                    if (inside(mx, my, s.hx, s.hy - 2, s.hw, 12)) {
                        if (b == 0) {
                            dragHue = s;
                            updateHue(mx);
                        } else if (b == 1) {
                            s.hasColor = false;
                            ConfigManager.save();
                        }
                        return true;
                    }
                    if (m.canToggle() && inside(mx, my, s.bx, s.by, s.bw, 13)) {
                        if (b == 0) {
                            bindListen = s;
                        } else if (b == 1) {
                            setKey(s, -1);
                            ConfigManager.save();
                        }
                        return true;
                    }
                }
            }
        }
        return true;
    }

    private void settingClick(Setting s, int button, int mx) {
        if (s instanceof BoolSetting bs) {
            if (button == 0) bs.toggle();
        } else if (s instanceof ModeSetting ms) {
            if (button == 0) ms.next();
            else if (button == 1) ms.prev();
        } else if (s instanceof NumberSetting ns) {
            if (button == 0) {
                dragNumber = ns;
                updateSlider(mx);
            }
        }
        ConfigManager.save();
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        int mx = (int) click.x();
        if (dragNumber != null) {
            updateSlider(mx);
            return true;
        }
        if (dragTheme >= 0) {
            updateThemeSlider(mx);
            return true;
        }
        if (dragHue != null) {
            updateHue(mx);
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragNumber != null || dragTheme >= 0 || dragHue != null) {
            dragNumber = null;
            dragTheme = -1;
            dragHue = null;
            ConfigManager.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (closing) return true;
        if (inVp((int) mouseX, (int) mouseY)) {
            scrollTarget = Math.max(0f, Math.min(maxScroll, scrollTarget - (float) verticalAmount * 26f));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (bindListen != null) {
            ModState s = bindListen;
            bindListen = null;
            if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
                setKey(s, -1);
            } else if (key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_RIGHT_SHIFT) {
                setKey(s, key);
            }
            ConfigManager.save();
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && !query.isEmpty()) {
            qb.setLength(0);
            setQuery();
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && qb.length() > 0) {
            qb.setLength(qb.offsetByCodePoints(qb.length(), -1));
            setQuery();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (closing) return true;
        if (bindListen != null) return true;
        int cp = input.codepoint();
        if (cp < 32 || cp == 127) return false;
        if (qb.length() < 24) {
            qb.appendCodePoint(cp);
            setQuery();
        }
        return true;
    }
}
