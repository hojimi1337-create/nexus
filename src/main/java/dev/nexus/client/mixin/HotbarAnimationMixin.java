package dev.nexus.client.mixin;

import dev.nexus.client.OverlayAnimations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class HotbarAnimationMixin {
    @Inject(method = "renderItemHotbar(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"))
    private void nexus$animateHotbar(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        int slot = client.player == null ? -1 : client.player.getInventory().getSelectedSlot();
        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0F, OverlayAnimations.hotbarOffset(slot));
    }

    @Inject(method = "renderItemHotbar(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V", at = @At("RETURN"))
    private void nexus$restoreHotbar(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        graphics.pose().popMatrix();
    }
}
