package com.qwer.visuals.mixin;

import com.qwer.visuals.module.impl.viewmodel.RemovalsModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {

    /** renderOverlay(DrawContext, Identifier, float): тыквенный блюр и контур порошкового снега. */
    @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$noPumpkinSnow(DrawContext context, Identifier texture, float opacity, CallbackInfo ci) {
        if (!RemovalsModule.hidePumpkinSnow() || texture == null) return;
        String path = texture.getPath();
        if (path.contains("pumpkinblur") || path.contains("powder_snow_outline")) ci.cancel();
    }

    @Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$noVignette(CallbackInfo ci) {
        if (RemovalsModule.hideVignette()) ci.cancel();
    }

    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$noPortal(CallbackInfo ci) {
        if (RemovalsModule.hidePortal()) ci.cancel();
    }

    /** Совпадает со всеми перегрузками renderScoreboardSidebar. */
    @Inject(method = "renderScoreboardSidebar", at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$noScoreboard(CallbackInfo ci) {
        if (RemovalsModule.hideScoreboard()) ci.cancel();
    }
}
