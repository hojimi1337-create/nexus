package dev.nexus.client.mixin;

import dev.nexus.client.ClientModules;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float nexus$freeLookYaw(float original) {
        return ClientModules.isEnabled("FreeLook") ? ClientModules.getFreeLookYaw() : original;
    }

    @ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float nexus$freeLookPitch(float original) {
        return ClientModules.isEnabled("FreeLook") ? ClientModules.getFreeLookPitch() : original;
    }
}
