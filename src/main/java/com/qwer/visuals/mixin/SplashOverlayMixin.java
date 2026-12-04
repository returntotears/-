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
