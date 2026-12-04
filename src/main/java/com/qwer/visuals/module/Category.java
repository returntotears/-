package com.qwer.visuals.module;

public enum Category {
    HUD("HUD"),
    VISUALS("Visuals"),
    VIEWMODEL("Viewmodel"),
    COSMETICS("Cosmetics"),
    MISC("Misc"),
    THEME("Theme");

    /** Старые категории: оставлены как алиасы, чтобы не ломать существующие модули. */
    public static final Category RENDER = VISUALS;
    public static final Category INTERFACE = THEME;

    public final String title;

    Category(String title) {
        this.title = title;
    }
}
