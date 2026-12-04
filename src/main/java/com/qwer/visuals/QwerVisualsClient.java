package com.qwer.visuals;

import com.qwer.visuals.config.ConfigManager;
import com.qwer.visuals.gui.ClickGuiScreen;
import com.qwer.visuals.knife.KnifeModelLoader;
import com.qwer.visuals.hud.HudRenderer;
import com.qwer.visuals.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class QwerVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "qwervisuals";
    public static final Logger LOGGER = LoggerFactory.getLogger("Qwer Visuals");

    private boolean shiftDown;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        KnifeModelLoader.init();
        ConfigManager.load();

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.of(MOD_ID, "hud"),
                HudRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(c -> ConfigManager.save());
        LOGGER.info("Qwer Visuals loaded");
    }

    private void onTick(MinecraftClient client) {
        long handle = client.getWindow().getHandle();
        boolean down = GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (down && !shiftDown && client.currentScreen == null && client.world != null) {
            client.setScreen(new ClickGuiScreen(null));
        }
        shiftDown = down;
        ClickGuiScreen.tickBinds(client);
        ModuleManager.tick(client);
    }
}
