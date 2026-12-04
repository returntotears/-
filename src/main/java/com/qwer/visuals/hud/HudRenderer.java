package com.qwer.visuals.hud;

import com.qwer.visuals.module.HudModule;
import com.qwer.visuals.module.ModuleManager;
import com.qwer.visuals.module.impl.GlassStyleModule;
import com.qwer.visuals.util.Animation;
import com.qwer.visuals.util.FrameSync;
import com.qwer.visuals.util.Glass;
import com.qwer.visuals.util.Render2D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public final class HudRenderer {
    private HudRenderer() {}

    public static void render(DrawContext g, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        FrameSync.beginFrame();
        GlassStyleModule gs = ModuleManager.glass;
        Glass.sync(gs);
        Animation.instant = !gs.animations();

        int sw = g.getScaledWindowWidth();
        int sh = g.getScaledWindowHeight();
        int y = 8;
        HudModule[] list = ModuleManager.hudModules();
        for (int i = 0; i < list.length; i++) {
            HudModule m = list[i];
            m.enableAnim.set(m.isEnabled() ? 1f : 0f);
            float a = m.enableAnim.update(12f);
            if (a <= 0.01f) continue;
            Render2D.alpha = a;
            int used = m.renderHud(g, mc, 8, y, sw, sh);
            if (m.stacked()) y += Math.round((used + 4) * a);
        }
        Render2D.alpha = 1f;
    }
}
