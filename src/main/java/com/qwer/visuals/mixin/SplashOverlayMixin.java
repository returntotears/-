package com.qwer.visuals.mixin;

import com.qwer.visuals.util.FrameSync;
import com.qwer.visuals.util.Render2D;
import com.qwer.visuals.util.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.resource.ResourceReload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import java.util.Optional;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Заменяет ванильный экран загрузки (красный фон + логотип Mojang) на экран Qwer Visuals.
 * Завершение загрузки и закрытие оверлея выполняет ванильный tick(), здесь только отрисовка.
 */
@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {

    @Shadow @Final private MinecraftClient client;
    @Shadow @Final private ResourceReload reload;
    @Shadow @Final private boolean reloading;
    @Shadow private float progress;
    @Shadow private long reloadCompleteTime;
    @Shadow private long reloadStartTime;
    @Shadow @Final private Consumer<Optional<Throwable>> exceptionHandler;

    @Unique private static final Identifier QV_LOGO = Identifier.of("qwervisuals", "textures/gui/logo.png");
    @Unique private static final int QV_LOGO_SIZE = 96;
    @Unique private static final int QV_LOGO_TEX = 512;
    @Unique private static final float QV_START_Y = -70f;
    @Unique private static final float QV_SLIDE_SECONDS = 0.45f;
    @Unique private static final int QV_BAR_W = 160;
    @Unique private static final int QV_BAR_H = 3;
    @Unique private static final String QV_TEXT = "Загрузка";

    @Unique private double qwervisuals$start = -1.0;
    @Unique private long qwervisuals$lastNano;
    @Unique private float qwervisuals$smooth;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void qwervisuals$renderCustom(DrawContext context, int mouseX, int mouseY, float deltaTicks, CallbackInfo ci) {
        ci.cancel();

        float prevAlpha = Render2D.alpha;
        try {
            double now = FrameSync.time();
            if (qwervisuals$start < 0.0) qwervisuals$start = now;
            float since = (float) (now - qwervisuals$start);

            int w = context.getScaledWindowWidth();
            int h = context.getScaledWindowHeight();

            // --- прозрачность: fade-in при перезагрузке ресурсов, fade-out после завершения
            long ms = Util.getMeasuringTimeMs();

            // --- завершение загрузки: ванильный render() отменён, поэтому дублируем его логику.
            //     Условие reloadCompleteTime == -1 исключает двойной вызов, если её уже выполнил tick().
            if (reloading && reloadStartTime == -1L) reloadStartTime = ms;
            if (reloadCompleteTime == -1L && reload.isComplete()
                    && (!reloading || (reloadStartTime > -1L && ms - reloadStartTime >= 1000L))) {
                try {
                    reload.throwException();
                    exceptionHandler.accept(Optional.empty());
                } catch (Throwable t) {
                    exceptionHandler.accept(Optional.of(t));
                }
                reloadCompleteTime = ms;
                if (client.currentScreen != null) {
                    client.currentScreen.init(client,
                            client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight());
                }
            }
            // --- после fade-out снимаем оверлей, иначе он блокирует ввод в меню
      if (reloadCompleteTime > -1L && ms - reloadCompleteTime >= 1000L) {
                client.setOverlay(null);
            }
            float fadeOut = reloadCompleteTime > -1L
                    ? MathHelper.clamp((ms - reloadCompleteTime) / 1000f, 0f, 1f) : 0f;
            float fadeIn = reloading ? FrameSync.smoothstep(since / 0.25f) : 1f;
            float vis = fadeIn * (1f - FrameSync.smoothstep(fadeOut));

            // --- текущий экран под оверлеем (F3+T / плавное исчезновение после загрузки)
            Screen screen = client.currentScreen;
            if (screen != null && (reloading || reloadCompleteTime > -1L)) {
                screen.render(context, 0, 0, deltaTicks);
            }

            // --- фон: подложка ThemeManager; при reloading == true - затемнение поверх экрана
            ThemeManager theme = ThemeManager.get();
            int bgRgb = theme.getBackgroundColor() & 0xFFFFFF;
            int bgAlpha = reloading ? 170 : 255;
            context.fill(0, 0, w, h, Render2D.mulAlpha(Render2D.argb(bgAlpha, bgRgb), vis));

            // --- логотип: выезжает сверху (y = -70 -> центр) за 0.45 c
            float t = FrameSync.smoothstep(since / QV_SLIDE_SECONDS);
            int groupH = QV_LOGO_SIZE + 14 + 9 + 10 + QV_BAR_H;
            float targetY = (h - groupH) / 2f;
            int logoY = Math.round(QV_START_Y + (targetY - QV_START_Y) * t);
            int logoX = (w - QV_LOGO_SIZE) / 2;

            context.drawTexture(
                    RenderPipelines.GUI_TEXTURED, QV_LOGO,
                    logoX, logoY,
                    0f, 0f,
                    QV_LOGO_SIZE, QV_LOGO_SIZE,
                    QV_LOGO_TEX, QV_LOGO_TEX,
                    QV_LOGO_TEX, QV_LOGO_TEX,
                    Render2D.mulAlpha(0xFFFFFFFF, vis));

            // --- текст и прогресс появляются вместе с логотипом
            Render2D.alpha = vis * t;

            float lum = (0.299f * ((bgRgb >> 16) & 255) + 0.587f * ((bgRgb >> 8) & 255) + 0.114f * (bgRgb & 255)) / 255f;
            int textRgb = lum > 0.6f ? 0x1B2230 : 0xFFFFFF;

            int dots = 1 + (int) (now * 2.5) % 3; // 1..3
            String label = QV_TEXT + ".".repeat(dots);
            int textX = (w - Render2D.width(QV_TEXT + "...")) / 2; // фиксированный x - без дёрганья
            int textY = logoY + QV_LOGO_SIZE + 14;
            Render2D.text(context, label, textX, textY, Render2D.argb(255, textRgb), false);

            // --- прогресс: поле progress + собственное сглаживание от reload.getProgress()
            long nano = System.nanoTime();
            float dt = qwervisuals$lastNano == 0L ? 0.016f : Math.min((nano - qwervisuals$lastNano) * 1.0e-9f, 0.1f);
            qwervisuals$lastNano = nano;
            float target = reload.isComplete() ? 1f : MathHelper.clamp(reload.getProgress(), 0f, 1f);
            qwervisuals$smooth += (target - qwervisuals$smooth) * Math.min(1f, dt * 6f);
            float p = MathHelper.clamp(Math.max(progress, qwervisuals$smooth), 0f, 1f);

            int barX = (w - QV_BAR_W) / 2;
            int barY = textY + 9 + 10;
            int track = Render2D.argb(70, textRgb);
            Render2D.rounded(context, barX, barY, QV_BAR_W, QV_BAR_H, 1, track, track);

            int fillW = Math.round(QV_BAR_W * p);
            if (fillW > 0) {
                int c0 = theme.getAnimatedColor(0, 255);
                int c1 = theme.getAnimatedColor(5, 255);
                for (int i = 0; i < fillW; i += 2) {
                    int seg = Math.min(2, fillW - i);
                    int col = Render2D.a(Render2D.lerp(c0, c1, i / (float) QV_BAR_W));
                    context.fill(barX + i, barY, barX + i + seg, barY + QV_BAR_H, col);
                }
            }
        } finally {
            Render2D.alpha = prevAlpha;
        }
    }
}
