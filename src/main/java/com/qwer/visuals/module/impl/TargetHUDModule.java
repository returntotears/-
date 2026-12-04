package com.qwer.visuals.module.impl;

import com.qwer.visuals.gui.HudEditorScreen;
import com.qwer.visuals.module.HudModule;
import com.qwer.visuals.module.setting.BoolSetting;
import com.qwer.visuals.util.FrameSync;
import com.qwer.visuals.util.Glass;
import com.qwer.visuals.util.Render2D;
import com.qwer.visuals.util.ThemeManager;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;

public final class TargetHUDModule extends HudModule {
    private static final int CARD_W = 172, FACE = 32, ITEM_EXTRA = 22;
    private static final double HIT_TIME = 5.0;

    private final BoolSetting showItems = add(new BoolSetting("Предметы", true));
    private final BoolSetting showArmor = add(new BoolSetting("Полоса брони", true));
    private final BoolSetting showDist = add(new BoolSetting("Дистанция", true));

    // цель
    private volatile LivingEntity lastHit;
    private volatile double lastHitT = -100.0;
    private LivingEntity target, cachedFor;
    private String nameText = "";

    // анимации (FrameSync)
    private double lastT;
    private float vis, healthShown;

    // кэш строк
    private int hpKey = -1, hpTextW;
    private String hpText = "";
    private int armorKey = -1;
    private String armorText = "";
    private int armorTextW;
    private int distKey = -1;
    private String distText = "";

    public TargetHUDModule() {
        super("TargetHUD", "Карточка цели: здоровье, броня, дистанция и предметы.");
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && entity instanceof LivingEntity le) {
                lastHit = le;
                lastHitT = FrameSync.time();
            }
            return ActionResult.PASS;
        });
    }

    @Override
    public boolean stacked() {
        return false;
    }

    @Override
    public boolean draggable() {
        return true;
    }

    // ----------------------------------------------------------------- render

    private ItemStack stackAt(int i) {
        return switch (i) {
            case 0 -> target.getEquippedStack(EquipmentSlot.HEAD);
            case 1 -> target.getEquippedStack(EquipmentSlot.CHEST);
            case 2 -> target.getEquippedStack(EquipmentSlot.LEGS);
            case 3 -> target.getEquippedStack(EquipmentSlot.FEET);
            case 4 -> target.getMainHandStack();
            default -> target.getOffHandStack();
        };
    }

    private static void drawGradientBar(DrawContext g, ThemeManager tm, int x, int y, int w, int h, int fill, int alpha, int shift) {
        for (int px = 0; px < fill; px += 3) {
            int seg = Math.min(3, fill - px);
            g.fill(x + px, y, x + px + seg, y + h, Render2D.a(tm.getAnimatedColor(px / 3 + shift, alpha)));
        }
    }

    @Override
    public int renderHud(DrawContext g, MinecraftClient mc, int x, int y, int sw, int sh) {
        if (mc.player == null) return 0;
        double now = FrameSync.time();
        float dt = (float) (now - lastT);
        lastT = now;
        if (dt < 0f) dt = 0f;
        else if (dt > 0.1f) dt = 0.1f;

        // выбор цели
        LivingEntity cand = null;
        if (mc.currentScreen instanceof HudEditorScreen) {
            cand = mc.player;
        } else {
            Entity te = mc.targetedEntity;
            LivingEntity lh = lastHit;
            if (te instanceof LivingEntity le && le.isAlive() && le != mc.player) {
                cand = le;
            } else if (lh != null && lh.isAlive() && now - lastHitT < HIT_TIME) {
                cand = lh;
            }
        }

        float tv = cand != null ? 1f : 0f;
        vis += (tv - vis) * (1f - (float) Math.exp(-14f * dt));
        if (Math.abs(tv - vis) < 0.004f) vis = tv;

        if (cand != null && cand != target) {
            target = cand;
            healthShown = Math.max(0f, cand.getHealth());
        }
        if (target == null || (cand == null && vis <= 0f)) {
            target = null;
            setBounds(0, 0, 0, 0);
            return 0;
        }

        ThemeManager tm = ThemeManager.get();
        int cr = Math.min(Math.round(tm.getCornerRadius()), 8);

        if (cachedFor != target) {
            cachedFor = target;
            nameText = Render2D.font().trimToWidth(target.getName().getString(), CARD_W - FACE - 66);
            hpKey = -1;
            armorKey = -1;
            distKey = -1;
        }

        float hp = Math.max(0f, target.getHealth());
        float max = Math.max(1f, target.getMaxHealth());
        healthShown += (hp - healthShown) * (1f - (float) Math.exp(-6f * dt));
        if (Math.abs(hp - healthShown) < 0.02f) healthShown = hp;
        int hk = Math.round(hp * 10f);
        if (hk != hpKey) {
            hpKey = hk;
            hpText = hk / 10 + "." + hk % 10;
            hpTextW = Render2D.width(hpText);
        }

        boolean armorOn = showArmor.get();
        boolean distOn = showDist.get();
        boolean itemsOn = showItems.get();
        int pct = 0;
        if (armorOn) {
            pct = Math.min(100, target.getArmor() * 5);
            if (pct != armorKey) {
                armorKey = pct;
                armorText = "Броня " + pct + "%";
                armorTextW = Render2D.width(armorText);
            }
        }
        if (distOn) {
            int dk = Math.round(mc.player.distanceTo(target) * 10f);
            if (dk != distKey) {
                distKey = dk;
                distText = dk / 10 + "." + dk % 10 + " м";
            }
        }

        // раскладка
        boolean info = armorOn || distOn;
        int rightEnd = 26;
        if (info) rightEnd = 38;
        if (armorOn) rightEnd = 43;
        int contentH = Math.max(FACE + 12, rightEnd + 6);
        int w = CARD_W;
        int h = contentH + (itemsOn ? ITEM_EXTRA : 0);

        place(sw / 2 + 20, sh / 2 + 20, w, h, sw, sh);
        int px = hudX();
        int py = hudY();

        int cy0 = py + (isDragging() ? 0 : Math.round((1f - vis) * 8f));
        float prevAlpha = Render2D.alpha;
        Render2D.alpha = prevAlpha * vis;

        Glass.panel(g, px, cy0, w, h, 10);

        // иконка цели
        int fx = px + 6, fy = cy0 + 6;
        Render2D.rounded(g, fx, fy, FACE, FACE, cr, 0x50000000, 0x2E000000);
        Render2D.border(g, fx, fy, FACE, FACE, cr, 0x44FFFFFF);
        if (vis > 0.5f) {
            int size = Math.max(4, Math.round(28f / Math.max(0.4f, target.getHeight())));
            g.enableScissor(fx, fy, fx + FACE, fy + FACE);
            InventoryScreen.drawEntity(g, fx, fy, fx + FACE, fy + FACE, size, 0.0625f, fx + FACE / 2f, fy + 10f, target);
            g.disableScissor();
        }

        // имя и здоровье
        int tx = px + 6 + FACE + 6;
        int rw = w - (tx - px) - 6;
        float ratio = Math.min(1f, hp / max);
        Render2D.text(g, nameText, tx, cy0 + 7, 0xFFFFFFFF, true);
        Render2D.text(g, hpText, tx + rw - hpTextW, cy0 + 7, Render2D.lerp(0xFFFF5A5A, 0xFF7CFFB0, ratio), true);

        int by = cy0 + 19;
        Render2D.rounded(g, tx, by, rw, 6, 3, 0x66000000, 0x44000000);
        int fill = Math.round(rw * Math.max(0f, Math.min(1f, healthShown / max)));
        drawGradientBar(g, tm, tx, by, rw, 6, fill, 0xFF, 0);
        Render2D.border(g, tx, by, rw, 6, 3, 0x33FFFFFF);

        if (info) {
            if (distOn) Render2D.text(g, distText, tx, cy0 + 28, 0xFFC8D8EA, true);
            if (armorOn) Render2D.text(g, armorText, tx + rw - armorTextW, cy0 + 28, 0xFFBFD6FF, true);
        }
        if (armorOn) {
            int ay = cy0 + 39;
            Render2D.rounded(g, tx, ay, rw, 3, 1, 0x66000000, 0x44000000);
            int af = Math.round(rw * (pct / 100f));
            drawGradientBar(g, tm, tx, ay, rw, 3, af, 0xD0, 7);
        }

        // броня и предметы в руках
        if (itemsOn) {
            int iy = cy0 + contentH - 2;
            for (int i = 0; i < 6; i++) {
                int ix = px + 8 + i * 22 + (i >= 4 ? 6 : 0);
                Render2D.rounded(g, ix - 1, iy - 1, 18, 18, 3, 0x26FFFFFF, 0x12FFFFFF);
                ItemStack st = stackAt(i);
                if (st.isEmpty()) continue;
                if (vis > 0.5f) g.drawItem(st, ix, iy);
                if (st.isDamageable() && st.getMaxDamage() > 0) {
                    float dur = Math.max(0f, Math.min(1f, (st.getMaxDamage() - st.getDamage()) / (float) st.getMaxDamage()));
                    Render2D.rounded(g, ix, iy + 18, 16, 2, 1, 0x80000000, 0x80000000);
                    int dw = Math.max(1, Math.round(16f * dur));
                    int dc = Render2D.lerp(0xFFFF4A4A, 0xFF5CFF8A, dur);
                    Render2D.rounded(g, ix, iy + 18, dw, 2, 1, dc, dc);
                }
            }
        }

        Render2D.alpha = prevAlpha;
        return h;
    }
}
