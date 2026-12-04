package com.qwer.visuals.module.impl;

import com.qwer.visuals.module.Category;
import com.qwer.visuals.module.Module;
import com.qwer.visuals.module.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

/** Клиентское ночное зрение (визуальный эффект, без влияния на сервер). */
public final class FullbrightModule extends Module {
    private final BoolSetting hideIcon = add(new BoolSetting("Hide effect icon", true));
    private boolean owned;

    public FullbrightModule() {
        super("Fullbright", "Полная яркость: клиентский эффект ночного зрения.", Category.RENDER);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) return;
        StatusEffectInstance cur = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (cur == null || (owned && cur.getDuration() < 600)) {
            mc.player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.NIGHT_VISION, 1200, 0, false, false, !hideIcon.get()));
            owned = true;
        }
    }

    @Override
    public void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (owned && mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        owned = false;
    }
}
