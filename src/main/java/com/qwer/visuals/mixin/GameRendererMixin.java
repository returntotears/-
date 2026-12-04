package com.qwer.visuals.mixin;

import com.qwer.visuals.module.impl.viewmodel.NoNauseaModule;
import com.qwer.visuals.module.impl.viewmodel.RemovalsModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Shadow @Final private MinecraftClient client;

    @Unique private float qwervisuals$nausea;
    @Unique private float qwervisuals$lastNausea;
    @Unique private boolean qwervisuals$nauseaSaved;

    // --- анимация тотема
    @Inject(method = {"showFloatingItem", "renderFloatingItem"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$noTotem(CallbackInfo ci) {
        if (RemovalsModule.hideTotem()) ci.cancel();
    }

    // --- тряска экрана (тошнота + портал): на время renderWorld обнуляем интенсивность,
    //     эффект затемнения портала в HUD читает те же поля уже вне renderWorld
    @Inject(method = "renderWorld", at = @At("HEAD"), require = 0)
    private void qwervisuals$shakeStart(CallbackInfo ci) {
        qwervisuals$nauseaSaved = false;
        if (!NoNauseaModule.noShake()) return;
        ClientPlayerEntity player = client.player;
        if (player == null) return;
        qwervisuals$nausea = player.nauseaIntensity;
        qwervisuals$lastNausea = player.lastNauseaIntensity;
        qwervisuals$nauseaSaved = true;
        player.nauseaIntensity = 0f;
        player.lastNauseaIntensity = 0f;
    }

    @Inject(method = "renderWorld", at = @At("RETURN"), require = 0)
    private void qwervisuals$shakeEnd(CallbackInfo ci) {
        if (!qwervisuals$nauseaSaved) return;
        qwervisuals$nauseaSaved = false;
        ClientPlayerEntity player = client.player;
        if (player == null) return;
        player.nauseaIntensity = qwervisuals$nausea;
        player.lastNauseaIntensity = qwervisuals$lastNausea;
    }

    // --- качание камеры при ходьбе
    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$noBob(CallbackInfo ci) {
        if (NoNauseaModule.noBob()) ci.cancel();
    }

    // --- наклон камеры при уроне
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$noHurtTilt(CallbackInfo ci) {
        if (NoNauseaModule.noHurtTilt()) ci.cancel();
    }
}
