package dev.nexus.client.mixin;

import dev.nexus.client.ClientModules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "turnPlayer(D)V", at = @At("HEAD"), cancellable = true)
    private void nexus$redirectMouseToFreeLook(double movementTime, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (!ClientModules.isEnabled("FreeLook") || client.player == null) return;
        MouseHandlerAccessor accessor = (MouseHandlerAccessor)(Object)this;
        double deltaX = accessor.nexus$getAccumulatedDX();
        double deltaY = accessor.nexus$getAccumulatedDY();
        accessor.nexus$setAccumulatedDX(0.0);
        accessor.nexus$setAccumulatedDY(0.0);
        ClientModules.updateFreeLook(deltaX, deltaY, client);
        ci.cancel();
    }
}
