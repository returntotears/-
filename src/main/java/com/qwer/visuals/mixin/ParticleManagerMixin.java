package com.qwer.visuals.mixin;

import com.qwer.visuals.module.impl.viewmodel.RemovalsModule;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleManager.class)
public abstract class ParticleManagerMixin {

    @Inject(
            method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$filterParticles(ParticleEffect effect, double x, double y, double z,
                                             double vx, double vy, double vz,
                                             CallbackInfoReturnable<Particle> cir) {
        if (RemovalsModule.hideParticle(effect.getType())) cir.setReturnValue(null);
    }
}
