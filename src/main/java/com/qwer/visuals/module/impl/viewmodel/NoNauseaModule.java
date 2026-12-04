package com.qwer.visuals.module.impl.viewmodel;

import com.qwer.visuals.module.Category;
import com.qwer.visuals.module.Module;
import com.qwer.visuals.module.setting.BoolSetting;

public final class NoNauseaModule extends Module {
    public static NoNauseaModule INSTANCE;

    private final BoolSetting shake = add(new BoolSetting("Тряска экрана (тошнота и портал)", true));
    private final BoolSetting fov = add(new BoolSetting("Рывки FOV (бег, лук, зелья)", true));
    private final BoolSetting bob = add(new BoolSetting("Качание камеры при ходьбе", false));
    private final BoolSetting hurtTilt = add(new BoolSetting("Наклон камеры при уроне", true));

    public NoNauseaModule() {
        super("No Nausea", "Убирает тряску и рывки камеры", Category.VIEWMODEL);
        INSTANCE = this;
    }

    private static boolean on(BoolSetting s) {
        return INSTANCE != null && INSTANCE.isEnabled() && s.get();
    }

    public static boolean noShake()    { return INSTANCE != null && on(INSTANCE.shake); }
    public static boolean noFovKick()  { return INSTANCE != null && on(INSTANCE.fov); }
    public static boolean noBob()      { return INSTANCE != null && on(INSTANCE.bob); }
    public static boolean noHurtTilt() { return INSTANCE != null && on(INSTANCE.hurtTilt); }
}
