package com.qwer.visuals.module.impl.viewmodel;

import com.qwer.visuals.module.Category;
import com.qwer.visuals.module.Module;
import com.qwer.visuals.module.setting.BoolSetting;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;

public final class RemovalsModule extends Module {
    public static RemovalsModule INSTANCE;

    private final BoolSetting fire = add(new BoolSetting("Огонь на экране", true));
    private final BoolSetting water = add(new BoolSetting("Вода на экране", true));
    private final BoolSetting pumpkinSnow = add(new BoolSetting("Тыква и снег", true));
    private final BoolSetting vignette = add(new BoolSetting("Виньетка", true));
    private final BoolSetting portal = add(new BoolSetting("Эффект портала", true));
    private final BoolSetting totem = add(new BoolSetting("Анимация тотема", false));
    private final BoolSetting bossBar = add(new BoolSetting("Боссбар", false));
    private final BoolSetting scoreboard = add(new BoolSetting("Скорборд", false));
    private final BoolSetting rain = add(new BoolSetting("Ванильный дождь", false));
    private final BoolSetting clouds = add(new BoolSetting("Облака", false));
    private final BoolSetting explosions = add(new BoolSetting("Частицы взрывов", false));
    private final BoolSetting potions = add(new BoolSetting("Частицы зелий", false));

    public RemovalsModule() {
        super("Removals", "Убирает лишние эффекты и элементы интерфейса", Category.VIEWMODEL);
        INSTANCE = this;
    }

    private static boolean on(BoolSetting s) {
        return INSTANCE != null && INSTANCE.isEnabled() && s.get();
    }

    public static boolean hideFire()        { return INSTANCE != null && on(INSTANCE.fire); }
    public static boolean hideWater()       { return INSTANCE != null && on(INSTANCE.water); }
    public static boolean hidePumpkinSnow() { return INSTANCE != null && on(INSTANCE.pumpkinSnow); }
    public static boolean hideVignette()    { return INSTANCE != null && on(INSTANCE.vignette); }
    public static boolean hidePortal()      { return INSTANCE != null && on(INSTANCE.portal); }
    public static boolean hideTotem()       { return INSTANCE != null && on(INSTANCE.totem); }
    public static boolean hideBossBar()     { return INSTANCE != null && on(INSTANCE.bossBar); }
    public static boolean hideScoreboard()  { return INSTANCE != null && on(INSTANCE.scoreboard); }
    public static boolean hideRain()        { return INSTANCE != null && on(INSTANCE.rain); }
    public static boolean hideClouds()      { return INSTANCE != null && on(INSTANCE.clouds); }

    /** true, если частицу такого типа нужно отбросить. */
    public static boolean hideParticle(ParticleType<?> type) {
        if (INSTANCE == null || !INSTANCE.isEnabled()) return false;
        if (INSTANCE.explosions.get()
                && (type == ParticleTypes.EXPLOSION || type == ParticleTypes.EXPLOSION_EMITTER)) {
            return true;
        }
        return INSTANCE.potions.get()
                && (type == ParticleTypes.ENTITY_EFFECT
                || type == ParticleTypes.EFFECT
                || type == ParticleTypes.INSTANT_EFFECT);
    }
}
