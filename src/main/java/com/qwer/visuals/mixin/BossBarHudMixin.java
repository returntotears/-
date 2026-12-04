package com.qwer.visuals.mixin;

import com.qwer.visuals.module.impl.viewmodel.RemovalsModule;
import net.minecraft.client.gui.hud.BossBarHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossBarHud.class)
public abstract class BossBarHudMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$noBossBar(CallbackInfo ci) {
        if (RemovalsModule.hideBossBar()) ci.cancel();
    }
}
