package com.qwer.visuals.mixin;

import com.qwer.visuals.module.impl.viewmodel.NoNauseaModule;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerEntityMixin {

    /** Бег, лук, зелья скорости: множитель FOV всегда 1.0 (подзорная труба не затрагивается). */
    @Inject(method = "getFovMultiplier", at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$noFovKick(CallbackInfoReturnable<Float> cir) {
        if (!NoNauseaModule.noFovKick()) return;
        AbstractClientPlayerEntity self = (AbstractClientPlayerEntity) (Object) this;
        if (self.isUsingSpyglass()) return;
        cir.setReturnValue(1.0f);
    }
}
