package com.qwer.visuals.mixin;

import com.qwer.visuals.module.impl.viewmodel.RemovalsModule;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {

    @Inject(method = "renderWeather", at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$noRain(CallbackInfo ci) {
        if (RemovalsModule.hideRain()) ci.cancel();
    }

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$noClouds(CallbackInfo ci) {
        if (RemovalsModule.hideClouds()) ci.cancel();
    }
}
