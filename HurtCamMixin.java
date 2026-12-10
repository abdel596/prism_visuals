package com.abdel.prism.mixin;

import com.abdel.prism.config.Config;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class HurtCamMixin {
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void prism$noHurt(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (Config.NOHURT.enabled) ci.cancel();
    }
}
