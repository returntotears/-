package com.qwer.visuals.module.impl;

import com.qwer.visuals.knife.KnifeModels;
import com.qwer.visuals.module.Category;
import com.qwer.visuals.module.Module;
import com.qwer.visuals.module.setting.BoolSetting;
import com.qwer.visuals.module.setting.ModeSetting;
import com.qwer.visuals.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;

/** Подмена любых мечей (ItemTags.SWORDS) на выбранный нож CS2. */
public final class KnifeChangerModule extends Module {
    public static KnifeChangerModule INSTANCE;

    private static final float DRAW_MS = 450f;
    private static final float INSPECT_MS = 1800f;

    private final ModeSetting model = add(new ModeSetting("Model", "Bayonet", KnifeModels.modelNames()));
    private final ModeSetting skin = add(new ModeSetting("Skin", "Autotronic", KnifeModels.skinNames()));
    private final NumberSetting size = add(new NumberSetting("Size", 1.0, 0.5, 1.5, 0.05));
    private final BoolSetting inspectAnim = add(new BoolSetting("Inspect (R)", true));
    private final BoolSetting drawAnim = add(new BoolSetting("Draw animation", true));

    private long drawStart = -1L;
    private long inspectStart = -1L;
    private int lastSlot = -1;
    private boolean rWasDown;

    public KnifeChangerModule() {
        super("Knife Changer", "Replaces swords with CS2 style knives", Category.COSMETICS);
        INSTANCE = this;
    }

    // ------------------------------------------------------------------ state

    public KnifeModels.Model selectedModel() {
        return KnifeModels.Model.byDisplay(model.get());
    }

    public KnifeModels.Skin selectedSkin() {
        return KnifeModels.Skin.byDisplay(skin.get());
    }

    /** Вызывается из миксина: меч -> нож, остальное без изменений. */
    public ItemStack replace(ItemStack original) {
        if (!isEnabled() || original == null || original.isEmpty()) return original;
        if (!original.isIn(ItemTags.SWORDS)) return original;
        return KnifeModels.stackFor(selectedModel(), selectedSkin());
    }

    // -------------------------------------------------------------- lifecycle

    @Override
    public void onEnable() {
        lastSlot = -1;
        rWasDown = false;
        drawStart = System.currentTimeMillis();
        inspectStart = -1L;
    }

    @Override
    public void onDisable() {
        lastSlot = -1;
        rWasDown = false;
        drawStart = -1L;
        inspectStart = -1L;
    }

    /** Вызывается из ModuleManager.tick(), только пока модуль включён. */
    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null) {
            lastSlot = -1;
            rWasDown = false;
            return;
        }

        long now = System.currentTimeMillis();

        // доставание ножа при смене слота
        int slot = player.getInventory().getSelectedSlot();
        if (slot != lastSlot) {
            lastSlot = slot;
            drawStart = now;
            inspectStart = -1L;
        }

        // осмотр на R: без открытых экранов и только когда в руке меч (= нож)
        boolean down = mc.currentScreen == null
                && GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_R) == GLFW.GLFW_PRESS;
        if (down && !rWasDown && inspectAnim.get()
                && player.getMainHandStack().isIn(ItemTags.SWORDS)) {
            inspectStart = now;
        }
        rWasDown = down;
    }

    // ------------------------------------------------------------- animation

    /** Применяется прямо перед рендером предмета в первом лице (из миксина). */
    public void applyHandTransform(MatrixStack matrices) {
        long now = System.currentTimeMillis();

        if (drawAnim.get() && drawStart > 0L) {
            float p = MathHelper.clamp((now - drawStart) / DRAW_MS, 0f, 1f);
            if (p < 1f) {
                float inv = (1f - p) * (1f - p) * (1f - p); // ease-out cubic
                matrices.translate(0.0, -0.45 * inv, 0.20 * inv);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-65f * inv));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(30f * inv));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(80f * inv));
            }
        }

        if (inspectAnim.get() && inspectStart > 0L) {
            float t = (now - inspectStart) / INSPECT_MS;
            if (t >= 1f) {
                inspectStart = -1L;
            } else {
                float s = MathHelper.sin((float) Math.PI * t);
                float e = t * t * (3f - 2f * t); // smoothstep
                matrices.translate(-0.18 * s, 0.12 * s, 0.15 * s);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(360f * e));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(35f * s));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-25f * s));
            }
        }

        float sc = size.getF();
        matrices.scale(sc, sc, sc);
    }
}
