package com.qwer.visuals.module.impl;

import com.qwer.visuals.module.Category;
import com.qwer.visuals.module.Module;
import com.qwer.visuals.module.setting.BoolSetting;
import com.qwer.visuals.module.setting.ModeSetting;
import com.qwer.visuals.module.setting.NumberSetting;

/** Глобальная тема Liquid Glass: акцент, прозрачность, затемнение, анимации. */
public final class GlassStyleModule extends Module {
    private static final int[] ACCENTS = {0x7CC8FF, 0xFF9F6B, 0x6FF2C3, 0xB79CFF};

    private final ModeSetting accent = add(new ModeSetting("Accent", "Ice", "Ice", "Sunset", "Mint", "Lavender"));
    private final NumberSetting opacity = add(new NumberSetting("Glass opacity", 1.0, 0.5, 1.6, 0.05));
    private final NumberSetting dim = add(new NumberSetting("Background dim", 0.35, 0.0, 0.8, 0.05));
    private final BoolSetting animations = add(new BoolSetting("Animations", true));

    public GlassStyleModule() {
        super("Glass Style", "Тема Liquid Glass: цвет акцента, прозрачность стекла, затемнение фона.", Category.INTERFACE);
        setEnabled(true);
        enableAnim.snap(1f);
    }

    @Override
    public boolean canToggle() {
        return false;
    }

    public int accent() {
        return ACCENTS[accent.index()];
    }

    public float glassOpacity() {
        return opacity.getF();
    }

    public float dim() {
        return dim.getF();
    }

    public boolean animations() {
        return animations.get();
    }
}
