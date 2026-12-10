package com.abdel.prism.mixin;

import com.abdel.prism.config.Config;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HandMixin {
    @Unique
    private boolean prism$pushed;

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void prism$before(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                              float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                              VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        prism$pushed = Config.HAND.enabled;
        if (!prism$pushed) return;
        matrices.push();
        float side = hand == Hand.MAIN_HAND ? 1 : -1;
        matrices.translate(Config.HAND.get(0) * side, Config.HAND.get(1), Config.HAND.get(2));
        float scale = Config.HAND.get(3);
        // масштаб и вращение вокруг примерной точки, где лежит предмет
        matrices.translate(0.56f * side, -0.52f, -0.72f);
        matrices.scale(scale, scale, scale);
        float spin = Config.HAND.get(4);
        if (spin > 0) {
            float angle = (System.currentTimeMillis() % 360_000L) / 1000f * 90f * spin;
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(angle % 360f));
        }
        matrices.translate(-0.56f * side, 0.52f, 0.72f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void prism$after(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                             float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                             VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        if (prism$pushed) matrices.pop();
        prism$pushed = false;
    }
}
