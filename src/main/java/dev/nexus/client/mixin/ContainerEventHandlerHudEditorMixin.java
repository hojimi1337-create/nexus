package dev.nexus.client.mixin;

import dev.nexus.client.HudLayoutEditor;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ContainerEventHandler.class)
public interface ContainerEventHandlerHudEditorMixin {
    @Inject(method="mouseDragged(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z",at=@At("HEAD"),cancellable=true)
    default void nexus$dragHudOrHands(MouseButtonEvent event,double deltaX,double deltaY,CallbackInfoReturnable<Boolean> cir) {
        if((Object)this instanceof ChatScreen && HudLayoutEditor.mouseDragged(event.x(),event.y(),event.button())) cir.setReturnValue(true);
    }
    @Inject(method="mouseReleased(Lnet/minecraft/client/input/MouseButtonEvent;)Z",at=@At("HEAD"),cancellable=true)
    default void nexus$releaseHudOrHands(MouseButtonEvent event,CallbackInfoReturnable<Boolean> cir) {
        if((Object)this instanceof ChatScreen && HudLayoutEditor.mouseReleased(event.button())) cir.setReturnValue(true);
    }
}
