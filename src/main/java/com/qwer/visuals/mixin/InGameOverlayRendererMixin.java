package com.qwer.visuals.mixin;

import com.qwer.visuals.module.impl.viewmodel.RemovalsModule;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * require = 0: если у метода в этой версии другая сигнатура/имя - фича просто не сработает,
 * а игра не упадёт из-за "defaultRequire": 1.
 */
@Mixin(InGameOverlayRenderer.class)
public abstract class InGameOverlayRendererMixin {

    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void qwervisuals$noFire(CallbackInfo ci) {
        if (RemovalsModule.hideFire()) ci.cancel();
    }

    @Inject(method = "renderUnderwaterOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void qwervisuals$noWater(CallbackInfo ci) {
        if (RemovalsModule.hideWater()) ci.cancel();
    }

    /** В 1.21.8+ анимация тотема живёт в InGameOverlayRenderer. */
    @Inject(method = {"showFloatingItem", "setFloatingItem", "renderFloatingItem"},
            at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$noTotem(CallbackInfo ci) {
        if (RemovalsModule.hideTotem()) ci.cancel();
    }
}
