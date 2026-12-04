package com.qwer.visuals.mixin;

import com.qwer.visuals.knife.KnifeModels;
import com.qwer.visuals.module.impl.KnifeChangerModule;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Yarn 1.21.11:
 * HeldItemRenderer#renderFirstPersonItem(AbstractClientPlayerEntity, float, float, Hand,
 *   float, ItemStack, float, MatrixStack, OrderedRenderCommandQueue, int)
 *
 * Не забудь добавить "HeldItemRendererMixin" в массив "client" в qwervisuals.mixins.json.
 */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

    /** Меч -> виртуальный нож (item_model qwervisuals:knife_<model>_<skin>). */
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true)
    private ItemStack qwervisuals$swapSwordForKnife(ItemStack original) {
        KnifeChangerModule module = KnifeChangerModule.INSTANCE;
        return module == null ? original : module.replace(original);
    }

    /** Анимации/размер применяются прямо перед отрисовкой предмета в руке. */
    @Inject(
            method = "renderFirstPersonItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V"
            )
    )
    private void qwervisuals$knifeTransform(
            AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
            float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
            OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        KnifeChangerModule module = KnifeChangerModule.INSTANCE;
        if (module != null && module.isEnabled() && KnifeModels.isKnifeStack(item)) {
            module.applyHandTransform(matrices);
        }
    }
}
