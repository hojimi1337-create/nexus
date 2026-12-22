package dev.nexus.client.mixin;

import dev.nexus.client.NexusTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class NexusTitleScreenMixin {
    @Inject(method = "init()V", at = @At("HEAD"), cancellable = true)
    private void nexus$installNexusVisualMenu(CallbackInfo ci) {
        Minecraft.getInstance().setScreen(new NexusTitleScreen());
        ci.cancel();
    }
}
