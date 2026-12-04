package com.qwer.visuals.module;

import com.qwer.visuals.module.impl.*;
import com.qwer.visuals.module.impl.viewmodel.*;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    private static final List<Module> ALL = new ArrayList<>();
    private static HudModule[] hud = new HudModule[0];
    public static GlassStyleModule glass;

    private ModuleManager() {}

    public static void init() {
        if (!ALL.isEmpty()) return;
        glass = new GlassStyleModule();
        WatermarkModule watermark = new WatermarkModule();
        FpsModule fps = new FpsModule();
        CoordinatesModule coords = new CoordinatesModule();
        KeystrokesModule keys = new KeystrokesModule();
        FullbrightModule fullbright = new FullbrightModule();
        KnifeChangerModule knife = new KnifeChangerModule();
        RemovalsModule removals = new RemovalsModule();
        NoNauseaModule noNausea = new NoNauseaModule();

        ALL.add(glass);
        ALL.add(watermark);
        ALL.add(fps);
        ALL.add(coords);
        ALL.add(keys);
        ALL.add(fullbright);
        ALL.add(knife);
        ALL.add(removals);
        ALL.add(noNausea);

        hud = new HudModule[]{watermark, fps, coords, keys};
        watermark.setEnabled(true);
    }

    public static List<Module> all() {
        return ALL;
    }

    public static HudModule[] hudModules() {
        return hud;
    }

    public static Module[] ofCategory(Category c) {
        int n = 0;
        for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).category == c) n++;
        Module[] out = new Module[n];
        int k = 0;
        for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).category == c) out[k++] = ALL.get(i);
        return out;
    }

    public static void tick(MinecraftClient mc) {
        for (int i = 0; i < ALL.size(); i++) {
            Module m = ALL.get(i);
            if (m.isEnabled()) m.onTick(mc);
        }
    }
}
