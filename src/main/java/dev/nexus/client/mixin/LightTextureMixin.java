package dev.nexus.client.mixin;

import dev.nexus.client.ClientModules;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
    // AmbientLightFactor is the first float in the LightmapInfo buffer.
    @ModifyArg(
            method = "updateLightTexture(F)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;",
                    ordinal = 0
            ),
            index = 0
    )
    private float nexus$fullBrightAmbient(float original) {
        if (!ClientModules.isEnabled("FullBright")) return original;
        float strength = ClientModules.getBrightness() / 16.0F;
        return Math.max(original, strength);
    }

    // DarknessScale is the fifth float in LightmapInfo.
    @ModifyArg(
            method = "updateLightTexture(F)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;",
                    ordinal = 4
            ),
            index = 0
    )
    private float nexus$removeDarknessEffect(float original) {
        return ClientModules.isEnabled("FullBright") ? 0.0F : original;
    }

    // DarkenWorldFactor is the sixth float in LightmapInfo.
    @ModifyArg(
            method = "updateLightTexture(F)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;",
                    ordinal = 5
            ),
            index = 0
    )
    private float nexus$removeWorldDarkening(float original) {
        return ClientModules.isEnabled("FullBright") ? 0.0F : original;
    }
}
