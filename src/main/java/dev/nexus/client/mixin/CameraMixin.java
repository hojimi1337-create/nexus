package dev.nexus.client.mixin;

import dev.nexus.client.ClientModules;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Inject(method = "setup", at = @At("TAIL"))
    private void nexus$applyFreeCamPosition(Level level, Entity focusedEntity,
                                            boolean thirdPerson, boolean inverseView,
                                            float partialTick, CallbackInfo ci) {
        if (!ClientModules.isEnabled("FreeCam")) return;
        setPosition(ClientModules.getFreeCamX(),
                ClientModules.getFreeCamY(), ClientModules.getFreeCamZ());
    }

    @ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float nexus$freeLookYaw(float original) {
        if (ClientModules.isEnabled("FreeCam")) return ClientModules.getFreeCamYaw();
        return ClientModules.isEnabled("FreeLook") ? ClientModules.getFreeLookYaw() : original;
    }

    @ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float nexus$freeLookPitch(float original) {
        if (ClientModules.isEnabled("FreeCam")) return ClientModules.getFreeCamPitch();
        return ClientModules.isEnabled("FreeLook") ? ClientModules.getFreeLookPitch() : original;
    }
}
