package com.qwer.visuals.module.impl;

import com.google.gson.JsonObject;
import com.qwer.visuals.config.ConfigManager;
import com.qwer.visuals.module.HudModule;
import com.qwer.visuals.module.setting.Setting;
import com.qwer.visuals.util.FrameSync;
import com.qwer.visuals.util.Render2D;
import com.qwer.visuals.util.ThemeManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Keystrokes: W/A/S/D, ЛКМ/ПКМ с CPS, пробел, присед и одна настраиваемая клавиша.
 * Перетаскивается в редакторе HUD. Настройки открываются командой /keystrokes.
 */
public final class KeystrokesModule extends HudModule {
    private static final int K = 22, G = 2;
    private static final int KEYS = 9; // W A S D LMB RMB SPACE SHIFT CUSTOM
    private static final int CPS_CAP = 64;

    /** Скрытая целочисленная настройка (в общем GUI не отображается, высота 0). */
    private static final class IntSetting extends Setting {
        final String key;
        int v;

        IntSetting(String key, int def) {
            super(key);
            this.key = key;
            this.v = def;
        }

        @Override
        public int height() {
            return 0;
        }

        @Override
        public void save(JsonObject o) {
            o.addProperty(key, v);
        }

        @Override
        public void load(JsonObject o) {
            if (o.has(key)) v = o.get(key).getAsInt();
        }
    }

    /** Кольцевой буфер времён кликов. */
    private static final class Cps {
        final double[] t = new double[CPS_CAP];
        int head, size;
        boolean prev;

        void update(boolean down, double now) {
            if (down && !prev) {
                t[head] = now;
                head = (head + 1) % CPS_CAP;
                if (size < CPS_CAP) size++;
            }
            prev = down;
        }

        int get(double now) {
            int c = 0;
            for (int i = 0; i < size; i++) {
                double ts = t[(head - 1 - i + CPS_CAP * 2) % CPS_CAP];
                if (now - ts <= 1.0) c++;
                else break;
            }
            return c;
        }
    }

    private final IntSetting useTheme = add(new IntSetting("ksUseTheme", 1));
    private final IntSetting colBg = add(new IntSetting("ksColorBg", 0x99000000));
    private final IntSetting colOn = add(new IntSetting("ksColorOn", 0xE04FA3FF));
    private final IntSetting colText = add(new IntSetting("ksColorText", 0xFFFFFFFF));
    private final IntSetting customKey = add(new IntSetting("ksCustomKey", GLFW.GLFW_KEY_R));

    private final boolean[] down = new boolean[KEYS];
    private final float[] anim = new float[KEYS];
    private final Cps lmb = new Cps(), rmb = new Cps();
    private final int[] cpsVal = {-1, -1};
    private final String[] cpsText = {"0", "0"};

    private double lastT;
    private int lastCk = Integer.MIN_VALUE;
    private String ckLabel = "";

    public KeystrokesModule() {
        super("Keystrokes", "Клавиши движения, ЛКМ/ПКМ с CPS, пробел, присед и своя клавиша.");
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("keystrokes").executes(ctx -> {
                    MinecraftClient mc = MinecraftClient.getInstance();
                    mc.send(() -> mc.setScreen(new KeystrokesScreen()));
                    return 1;
                })));
    }

    @Override
    public boolean draggable() {
        return true;
    }

    @Override
    public boolean stacked() {
        return false;
    }

    // ------------------------------------------------------------------ helpers

    private static String keyName(int code) {
        if (code <= 0) return "—";
        if (code >= GLFW.GLFW_KEY_F1 && code <= GLFW.GLFW_KEY_F12) return "F" + (code - GLFW.GLFW_KEY_F1 + 1);
        switch (code) {
            case GLFW.GLFW_KEY_SPACE:
                return "SPC";
            case GLFW.GLFW_KEY_TAB:
                return "TAB";
            case GLFW.GLFW_KEY_CAPS_LOCK:
                return "CAPS";
            case GLFW.GLFW_KEY_LEFT_SHIFT:
            case GLFW.GLFW_KEY_RIGHT_SHIFT:
                return "SHF";
            case GLFW.GLFW_KEY_LEFT_CONTROL:
            case GLFW.GLFW_KEY_RIGHT_CONTROL:
                return "CTRL";
            case GLFW.GLFW_KEY_LEFT_ALT:
            case GLFW.GLFW_KEY_RIGHT_ALT:
                return "ALT";
            default:
                String n = GLFW.glfwGetKeyName(code, 0);
                return n == null ? "K" + code : n.toUpperCase();
        }
    }

    private static String hex(int c) {
        return String.format("%08X", c);
    }

    private void sample(MinecraftClient mc, double now) {
        GameOptions o = mc.options;
        down[0] = o.forwardKey.isPressed();
        down[1] = o.leftKey.isPressed();
        down[2] = o.backKey.isPressed();
        down[3] = o.rightKey.isPressed();
        down[4] = o.attackKey.isPressed();
        down[5] = o.useKey.isPressed();
        down[6] = o.jumpKey.isPressed();
        down[7] = o.sneakKey.isPressed();
        int ck = customKey.v;
        down[8] = ck > 0 && mc.currentScreen == null && InputUtil.isKeyPressed(mc.getWindow(), ck);

        lmb.update(down[4], now);
        rmb.update(down[5], now);
        int l = lmb.get(now), r = rmb.get(now);
        if (l != cpsVal[0]) {
            cpsVal[0] = l;
            cpsText[0] = Integer.toString(l);
        }
        if (r != cpsVal[1]) {
            cpsVal[1] = r;
            cpsText[1] = Integer.toString(r);
        }
        if (ck != lastCk) {
            lastCk = ck;
            ckLabel = keyName(ck);
        }
    }

    private void drawKey(DrawContext g, ThemeManager tm, int idx, int x, int y, int w, int h, int r,
                         String label, String sub) {
        int bg, on, txt;
        if (useTheme.v != 0) {
            bg = tm.getBackgroundColor();
            on = tm.getAnimatedColor(idx * 2, 0xE0);
            txt = 0xFFFFFFFF;
        } else {
            bg = colBg.v;
            on = colOn.v;
            txt = colText.v;
        }
        int col = Render2D.lerp(bg, on, anim[idx]);
        Render2D.rounded(g, x, y, w, h, r, col, col);
        Render2D.border(g, x, y, w, h, r, 0x33FFFFFF);

        int cx = x + w / 2;
        if (sub == null) {
            Render2D.textC(g, label, cx, y + (h - 9) / 2 + 1, txt, true);
        } else {
            Render2D.textC(g, label, cx, y + 3, txt, true);
            Render2D.textC(g, sub, cx, y + 12, Render2D.mulAlpha(txt, 0.75f), true);
        }
    }

    // ------------------------------------------------------------------ render

    @Override
    public int renderHud(DrawContext g, MinecraftClient mc, int x, int y, int sw, int sh) {
        if (mc.player == null) {
            setBounds(0, 0, 0, 0);
            return 0;
        }
        double now = FrameSync.time();
        float dt = (float) (now - lastT);
        lastT = now;
        if (dt < 0f) dt = 0f;
        else if (dt > 0.1f) dt = 0.1f;

        sample(mc, now);

        float k = 1f - (float) Math.exp(-20f * dt);
        for (int i = 0; i < KEYS; i++) {
            float t = down[i] ? 1f : 0f;
            anim[i] += (t - anim[i]) * k;
            if (Math.abs(t - anim[i]) < 0.004f) anim[i] = t;
        }

        final int W = 3 * K + 2 * G;
        final int row3 = 3 * (K + G);
        final int row4 = row3 + 18 + G;
        final int H = row4 + 14;

        place(8, sh - H - 60, W, H, sw, sh);
        int px = hudX(), py = hudY();

        ThemeManager tm = ThemeManager.get();
        int r = Math.min(Math.round(tm.getCornerRadius()), 4);

        drawKey(g, tm, 0, px + K + G, py, K, K, r, "W", null);
        drawKey(g, tm, 1, px, py + K + G, K, K, r, "A", null);
        drawKey(g, tm, 2, px + K + G, py + K + G, K, K, r, "S", null);
        drawKey(g, tm, 3, px + 2 * (K + G), py + K + G, K, K, r, "D", null);

        int mw = (W - G) / 2;
        int ry = py + 2 * (K + G);
        drawKey(g, tm, 4, px, ry, mw, K, r, "ЛКМ", cpsText[0]);
        drawKey(g, tm, 5, px + mw + G, ry, W - mw - G, K, r, "ПКМ", cpsText[1]);

        drawKey(g, tm, 7, px, py + row3, mw, 18, r, "Shift", null);
        drawKey(g, tm, 8, px + mw + G, py + row3, W - mw - G, 18, r, ckLabel, null);

        drawKey(g, tm, 6, px, py + row4, W, 14, r, "Пробел", null);
        return H;
    } public void openSettings() {
    MinecraftClient.getInstance().setScreen(new KeystrokesScreen());
}

    // ------------------------------------------------------------------ окно настроек (/keystrokes)

    public final class KeystrokesScreen extends Screen {
        private static final String[] NAMES = {"Фон клавиши", "При нажатии", "Текст"};

        private final IntSetting[] cols = {colBg, colOn, colText};
        private final TextFieldWidget[] fields = new TextFieldWidget[3];
        private ButtonWidget themeBtn, bindBtn;
        private boolean waiting;

        KeystrokesScreen() {
            super(Text.literal("Keystrokes"));
        }

        private Text themeLabel() {
            return Text.literal("Использовать цвета темы: " + (useTheme.v != 0 ? "Вкл" : "Выкл"));
        }

        private Text bindLabel() {
            return Text.literal(waiting ? "Нажмите клавишу... (Esc — убрать)" : "Своя клавиша: " + keyName(customKey.v));
        }

        private void refresh() {
            themeBtn.setMessage(themeLabel());
            bindBtn.setMessage(bindLabel());
            for (TextFieldWidget f : fields) f.setEditable(useTheme.v == 0);
        }

        private void parse(IntSetting c, String s) {
            if (s.length() != 6 && s.length() != 8) return;
            try {
                long v = Long.parseLong(s, 16);
                c.v = s.length() == 6 ? (int) (0xFF000000L | v) : (int) v;
            } catch (NumberFormatException ignored) {
            }
        }

        @Override
        protected void init() {
            int cx = width / 2;
            int top = height / 2 - 84;

            themeBtn = addDrawableChild(ButtonWidget.builder(themeLabel(), b -> {
                useTheme.v = useTheme.v != 0 ? 0 : 1;
                refresh();
            }).dimensions(cx - 100, top, 200, 20).build());

            for (int i = 0; i < 3; i++) {
                final IntSetting c = cols[i];
                TextFieldWidget f = new TextFieldWidget(textRenderer, cx - 20, top + 28 + i * 24, 120, 18, Text.empty());
                f.setMaxLength(8);
                f.setText(hex(c.v));
                f.setChangedListener(s -> parse(c, s));
                fields[i] = addDrawableChild(f);
            }

            bindBtn = addDrawableChild(ButtonWidget.builder(bindLabel(), b -> {
                waiting = true;
                refresh();
            }).dimensions(cx - 100, top + 104, 200, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                    .dimensions(cx - 100, top + 130, 200, 20).build());

            refresh();
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            if (waiting) {
                waiting = false;
                customKey.v = input.key() == GLFW.GLFW_KEY_ESCAPE ? -1 : input.key();
                refresh();
                return true;
            }
            return super.keyPressed(input);
        }

        @Override
        public void render(DrawContext g, int mouseX, int mouseY, float delta) {
            super.render(g, mouseX, mouseY, delta);
            int cx = width / 2;
            int top = height / 2 - 84;
            Render2D.textC(g, "Keystrokes — настройки", cx, top - 14, 0xFFFFFFFF, true);
            for (int i = 0; i < 3; i++) {
                int fy = top + 28 + i * 24;
                Render2D.text(g, NAMES[i], cx - 100, fy + 5, useTheme.v != 0 ? 0xFF808080 : 0xFFFFFFFF, true);
                g.fill(cx + 106, fy, cx + 120, fy + 18, 0xFF000000);
                g.fill(cx + 107, fy + 1, cx + 119, fy + 17, cols[i].v);
            }
        }

        @Override
        public void removed() {
            ConfigManager.save();
        }
    }
}
