package com.qwer.visuals.mixin;

import com.qwer.visuals.gui.ClickGuiScreen;
import com.qwer.visuals.module.HudModule;
import com.qwer.visuals.module.ModuleManager;
import com.qwer.visuals.util.Render2D;
import com.qwer.visuals.util.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Перетаскивание HUD-модулей прямо из чата:
 * ЛКМ по модулю - тащить, ПКМ - открыть ClickGUI.
 * Перетаскивание и отпускание отслеживаются в render() (опрос кнопки мыши), поэтому
 * не нужно вешаться на mouseDragged/mouseReleased, которых у ChatScreen может не быть.
 */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {

    @Unique
    private HudModule qwervisuals$dragging;

    @Inject(method = "render", at = @At("TAIL"))
    private void qwervisuals$renderHudFrames(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        // --- перетаскивание: пока ЛКМ зажата - двигаем, отпустили - сохраняем
        if (qwervisuals$dragging != null) {
            long window = MinecraftClient.getInstance().getWindow().getHandle();
            boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            if (down) {
                qwervisuals$dragging.dragTo(mouseX, mouseY);
            } else {
                qwervisuals$dragging.endDrag();
                qwervisuals$dragging = null;
            }
        }

        // --- рамки вокруг перетаскиваемых HUD-модулей
        ThemeManager tm = ThemeManager.get();
        HudModule[] list = ModuleManager.hudModules();
        for (int i = 0; i < list.length; i++) {
            HudModule hud = list[i];
            if (!hud.isEnabled() || !hud.draggable() || hud.hudW() <= 0) continue;
            boolean hovered = hud.hit(mouseX, mouseY);
            int color = (hovered || qwervisuals$dragging == hud)
                    ? tm.getAnimatedColor(i, 0xB4)
                    : 0x66FFFFFF;
            Render2D.border(context, hud.hudX() - 2, hud.hudY() - 2, hud.hudW() + 4, hud.hudH() + 4, 4, color);
        }
    }

    @Inject(
            method = "mouseClicked(Lnet/minecraft/client/gui/Click;Z)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void qwervisuals$onMouseClicked(Click click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        int mx = (int) click.x();
        int my = (int) click.y();
        int button = click.button();

        HudModule[] list = ModuleManager.hudModules();
        for (int i = list.length - 1; i >= 0; i--) {
            HudModule hud = list[i];
            if (!hud.isEnabled() || !hud.draggable() || !hud.hit(mx, my)) continue;

            if (button == 0) {
                if (hud.startDrag(mx, my)) {
                    qwervisuals$dragging = hud;
                    cir.setReturnValue(true);
                }
            } else if (button == 1) {
                MinecraftClient.getInstance().setScreen(new ClickGuiScreen((Screen) (Object) this));
                cir.setReturnValue(true);
            }
            return;
        }
    }
}
