package dev.nexus.client.mixin;

import dev.nexus.client.ClientModules;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Shadow
    public ClientInput input;

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void nexus$freezeLocalPlayerInput(CallbackInfo ci) {
        if (!ClientModules.isEnabled("FreeCam") || input == null) return;
        ClientInputAccessor accessor = (ClientInputAccessor)(Object)input;
        accessor.nexus$setKeyPresses(Input.EMPTY);
        accessor.nexus$setMoveVector(new Vec2(0.0F, 0.0F));
    }

    @Inject(method = "sendPosition", at = @At("HEAD"), cancellable = true)
    private void nexus$keepServerPlayerAtOriginalPosition(CallbackInfo ci) {
        if (ClientModules.isEnabled("FreeCam")) ci.cancel();
    }
}
