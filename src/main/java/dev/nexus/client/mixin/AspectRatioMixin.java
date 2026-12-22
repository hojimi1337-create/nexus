package dev.nexus.client.mixin;

import dev.nexus.client.ClientModules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class AspectRatioMixin {
    @Inject(method = "getProjectionMatrix(F)Lorg/joml/Matrix4f;", at = @At("RETURN"), cancellable = true)
    private void nexus$applyAspectRatio(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        if (!ClientModules.isEnabled("AspectRatio")) return;
        Minecraft client = Minecraft.getInstance();
        int windowWidth = client.getWindow().getWidth();
        int height = client.getWindow().getHeight();
        if (windowWidth <= 0 || height <= 0) return;
        float currentAspect = windowWidth / (float)height;
        float targetAspect = (float)ClientModules.getAspectRatio();
        if (targetAspect <= 0.0F) return;
        Matrix4f adjusted = new Matrix4f(cir.getReturnValue());
        adjusted.m00(adjusted.m00() * (currentAspect / targetAspect));
        cir.setReturnValue(adjusted);
    }
}
