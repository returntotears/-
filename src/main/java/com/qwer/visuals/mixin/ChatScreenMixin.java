package com.qwer.visuals.mixin;

import com.qwer.visuals.gui.ClickGuiScreen;
import com.qwer.visuals.module.HudModule;
import com.qwer.visuals.module.Module;
import com.qwer.visuals.module.ModuleManager;
import com.qwer.visuals.util.Render2D;
import com.qwer.visuals.util.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
    @Unique
    private HudModule draggingModule = null;

    @Inject(method = "render", at = @At("TAIL"))
    private void onRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        int accent = ThemeManager.get().getAnimatedColor(0, 180);
        for (Module module : ModuleManager.get().getModules()) {
            if (module instanceof HudModule hud && hud.isEnabled()) {
                float x = hud.getX();
                float y = hud.getY();
                float w = hud.getWidth();
                float h = hud.getHeight();
                boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
                int borderColor = (hovered || draggingModule == hud) ? accent : 0x66FFFFFF;
                Render2D.drawRoundedOutline(context, x - 2, y - 2, w + 4, h + 4, 4f, 1f, borderColor);
            }
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void onMouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        for (Module module : ModuleManager.get().getModules()) {
            if (module instanceof HudModule hud && hud.isEnabled()) {
                float x = hud.getX();
                float y = hud.getY();
                float w = hud.getWidth();
                float h = hud.getHeight();
                if (mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h) {
                    if (button == 0) {
                        draggingModule = hud;
                        hud.startDrag((float) mouseX, (float) mouseY);
                        cir.setReturnValue(true);
                        return;
                    } else if (button == 1) {
                        MinecraftClient.getInstance().setScreen(new ClickGuiScreen());
                        cir.setReturnValue(true);
                        return;
                    }
                }
            }
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void onMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY, CallbackInfoReturnable<Boolean> cir) {
        if (draggingModule != null && button == 0) {
            draggingModule.dragTo((float) mouseX, (float) mouseY);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void onMouseReleased(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (draggingModule != null && button == 0) {
            draggingModule.endDrag();
            draggingModule = null;
            cir.setReturnValue(true);
        }
    }
}
