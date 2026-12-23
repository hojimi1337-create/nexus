package dev.nexus.client.mixin;

import dev.nexus.client.ClientModules;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class NoRenderParticlesMixin {
    @Inject(method = "addParticlesPass", at = @At("HEAD"), cancellable = true)
    private void nexus$hideWorldParticles(CallbackInfo ci) {
        if (ClientModules.isNoRenderParticles()) ci.cancel();
    }
}
