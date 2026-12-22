package dev.nexus.client.mixin;

import dev.nexus.client.OverlayAnimations;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class ChatAnimationMixin {
    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"))
    private void nexus$markChatMessage(Component message, CallbackInfo ci) {
        OverlayAnimations.onChatMessage();
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At("HEAD"))
    private void nexus$animateChat(GuiGraphics graphics, Font font, int ticks, int mouseX, int mouseY,
                                   boolean chatting, boolean changeCursorOnInsertions, CallbackInfo ci) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0F, OverlayAnimations.chatOffset());
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At("RETURN"))
    private void nexus$restoreChat(GuiGraphics graphics, Font font, int ticks, int mouseX, int mouseY,
                                   boolean chatting, boolean changeCursorOnInsertions, CallbackInfo ci) {
        graphics.pose().popMatrix();
    }
}
