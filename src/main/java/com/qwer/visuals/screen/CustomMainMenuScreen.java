package com.qwer.visuals.screen;

import com.qwer.visuals.config.ConfigManager;
import com.qwer.visuals.gui.ClickGuiScreen;
import com.qwer.visuals.gui.GlassButton;
import com.qwer.visuals.module.ModuleManager;
import com.qwer.visuals.module.impl.GlassStyleModule;
import com.qwer.visuals.util.Animation;
import com.qwer.visuals.util.FrameSync;
import com.qwer.visuals.util.Glass;
import com.qwer.visuals.util.Render2D;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/** Главное меню Qwer Visuals (подменяет TitleScreen через TitleScreenMixin). */
public final class CustomMainMenuScreen extends Screen {
    private final WheatScene scene = new WheatScene();
    private final long openNano = System.nanoTime();

    private GlassButton[] buttons = new GlassButton[0];

    // плашка профиля
    private int plX, plY, plW, plH;
    private final Animation plHover = new Animation(0f);
    private boolean editing;
    private final StringBuilder editBuf = new StringBuilder(16);
    private String editText = "";

    private String lastName = "";
    private String greeting = "";
    private String initial = "?";

    public CustomMainMenuScreen() {
        super(Text.literal("Qwer Visuals"));
    }

    @Override
    protected void init() {
        int bw = Math.min(200, width - 40);
        int bh = 24, gap = 8;
        int x0 = width / 2 - bw / 2;
        int y0 = (int) (height * 0.40f);
        int half = (bw - gap) / 2;
        buttons = new GlassButton[]{
                new GlassButton(x0, y0, bw, bh, "Одиночная игра",
                        () -> client.setScreen(new SelectWorldScreen(this))),
                new GlassButton(x0, y0 + (bh + gap), bw, bh, "Сетевая игра",
                        () -> client.setScreen(new MultiplayerScreen(this))),
                new GlassButton(x0, y0 + 2 * (bh + gap), half, bh, "Настройки",
                        () -> client.setScreen(new OptionsScreen(this, client.options))),
                new GlassButton(x0 + half + gap, y0 + 2 * (bh + gap), half, bh, "Язык",
                        () -> client.setScreen(new LanguageOptionsScreen(this, client.options, client.getLanguageManager()))),
                new GlassButton(x0, y0 + 3 * (bh + gap), bw, bh, "Выход",
                        () -> client.scheduleStop())
        };
        plW = Math.min(170, Math.max(120, width / 2 - 20));
        plH = 30;
        plX = 12;
        plY = height - plH - 12;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        // фон рисуется в render() процедурной сценой
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        FrameSync.beginFrame();
        GlassStyleModule gs = ModuleManager.glass;
        Glass.sync(gs);
        Animation.instant = !gs.animations();
        Render2D.alpha = 1f;

        String name = ConfigManager.displayName();
        if (!name.equals(lastName)) {
            lastName = name;
            greeting = "Привет, " + name;
            initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
        }

        scene.render(g, width, height, FrameSync.time());

        float t = (System.nanoTime() - openNano) * 1.0e-9f;
        drawGreeting(g, t);

        for (int i = 0; i < buttons.length; i++) {
            Render2D.alpha = FrameSync.smoothstep((t - 0.35f - i * 0.07f) / 0.45f);
            if (Render2D.alpha > 0.01f) buttons[i].render(g, mx, my);
        }
        Render2D.alpha = FrameSync.smoothstep((t - 0.6f) / 0.5f);
        if (Render2D.alpha > 0.01f) drawPlaque(g, mx, my);

        Render2D.alpha = FrameSync.smoothstep((t - 0.8f) / 0.6f);
        String hint = "Right Shift — ClickGUI";
        Render2D.text(g, hint, width - Render2D.width(hint) - 10, height - 16, 0xC0FFFFFF, true);
        Render2D.alpha = 1f;
    }

    private void drawGreeting(DrawContext g, float t) {
        float f = FrameSync.smoothstep((t - 0.15f) / 1.2f);
        int a = (int) (f * 255f);
        if (a < 4) return;
        TextRenderer tr = Render2D.font();
        int tw = tr.getWidth(greeting);
        Matrix3x2fStack m = g.getMatrices();
        float baseY = height * 0.12f + (1f - f) * 8f;

        m.pushMatrix();
        m.translate(width / 2f, baseY);
        m.scale(3f, 3f);
        int x = -tw / 2;
        // мягкая тень (две полупрозрачные копии со смещением)
        m.pushMatrix();
        m.translate(0.9f, 0.9f);
        g.drawText(tr, greeting, x, 0, Render2D.argb((int) (a * 0.16f), 0x000000), false);
        m.popMatrix();
        m.pushMatrix();
        m.translate(0.45f, 0.45f);
        g.drawText(tr, greeting, x, 0, Render2D.argb((int) (a * 0.30f), 0x000000), false);
        m.popMatrix();
        g.drawText(tr, greeting, x, 0, Render2D.argb(a, 0xFFFFFF), false);
        m.popMatrix();

        String sub = "Qwer Visuals";
        int sw = tr.getWidth(sub);
        int sa = (int) (f * 190f);
        if (sa >= 6) {
            int sy = (int) (baseY + 34);
            g.drawText(tr, sub, width / 2 - sw / 2, sy, Render2D.argb(sa, 0xFFFFFF), true);
        }
    }

    private void drawPlaque(DrawContext g, int mx, int my) {
        boolean hov = !editing && inside(mx, my, plX, plY, plW, plH);
        plHover.set(hov ? 1f : 0f);
        float hv = plHover.update(14f);
        float s = 1f + 0.03f * hv;

        Matrix3x2fStack m = g.getMatrices();
        float cx = plX + plW * 0.5f, cy = plY + plH * 0.5f;
        m.pushMatrix();
        m.translate(cx, cy);
        m.scale(s, s);
        m.translate(-cx, -cy);

        Glass.capsule(g, plX, plY, plW, plH, plH / 2, hv, editing ? 0.35f : 0f);

        int ad = plH - 10, ax = plX + 5, ay = plY + 5;
        Render2D.rounded(g, ax, ay, ad, ad, ad / 2, Render2D.argb(0xF0, Glass.accent), Render2D.argb(0xA0, Glass.accent));
        Render2D.border(g, ax, ay, ad, ad, ad / 2, 0xAAFFFFFF);
        Render2D.textC(g, initial, ax + ad / 2, ay + (ad - 8) / 2, 0xFFFFFFFF, true);

        int tx = plX + plH + 2;
        if (editing) {
            Render2D.text(g, editText, tx, plY + 6, 0xFFFFFFFF, true);
            if (((System.nanoTime() / 500_000_000L) & 1L) == 0L) {
                int cw = Render2D.width(editText);
                g.fill(tx + cw + 1, plY + 5, tx + cw + 2, plY + 15, Render2D.a(0xFFFFFFFF));
            }
            Render2D.text(g, "Enter — сохранить", tx, plY + 17, 0xB0FFFFFF, false);
        } else {
            Render2D.text(g, lastName, tx, plY + 6, 0xFFFFFFFF, true);
            Render2D.text(g, "Сменить ник", tx, plY + 17, 0xB0FFFFFF, false);
        }
        m.popMatrix();
    }

    // ------------------------------------------------------------------ input

    private void startEdit() {
        editing = true;
        editBuf.setLength(0);
        editBuf.append(ConfigManager.displayName());
        if (editBuf.length() > 16) editBuf.setLength(16);
        editText = editBuf.toString();
    }

    private void commitEdit() {
        String s = editBuf.toString().trim();
        ConfigManager.nickname = s.equals(ConfigManager.sessionName()) ? "" : s;
        ConfigManager.save();
        editing = false;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        int mx = (int) click.x(), my = (int) click.y();
        boolean inPl = inside(mx, my, plX, plY, plW, plH);
        if (editing) {
            if (!inPl) commitEdit();
            return true;
        }
        if (inPl) {
            startEdit();
            return true;
        }
        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i].click(mx, my)) return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (editing) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                commitEdit();
            } else if (key == GLFW.GLFW_KEY_ESCAPE) {
                editing = false;
            } else if (key == GLFW.GLFW_KEY_BACKSPACE) {
                if (editBuf.length() > 0) {
                    editBuf.setLength(editBuf.length() - 1);
                    editText = editBuf.toString();
                }
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            client.setScreen(new ClickGuiScreen(this));
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (editing) {
            int cp = input.codepoint();
            if (editBuf.length() < 16 && (Character.isLetterOrDigit(cp) || cp == '_')) {
                editBuf.appendCodePoint(cp);
                editText = editBuf.toString();
            }
            return true;
        }
        return super.charTyped(input);
    }
}
