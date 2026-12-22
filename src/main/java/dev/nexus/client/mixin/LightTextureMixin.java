package dev.nexus.client.mixin;

import dev.nexus.client.ClientModules;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
    /*
     * In Minecraft 1.21.11 LightTexture writes LightmapInfo in this order:
     * AmbientLightFactor, SkyFactor, BlockFactor, NightVisionFactor,
     * DarknessScale, DarkenWorldFactor, BrightnessFactor.
     *
     * Raising AmbientLightFactor to 1 blends the lightmap fully with the
     * white AmbientColor, so even zero sky/block light becomes visible.
     */
    @ModifyArg(
            method = "updateLightTexture(F)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;",
                    ordinal = 0,
                    remap = false
            ),
            index = 0
    )
    private float nexus$fullBrightAmbient(float original) {
        if (!ClientModules.isEnabled("FullBright")) return original;
        return Math.max(original, ClientModules.getBrightness() / 16.0F);
    }
}
