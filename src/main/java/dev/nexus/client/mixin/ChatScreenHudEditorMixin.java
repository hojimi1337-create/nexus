package dev.nexus.client.mixin;

import dev.nexus.client.HudLayoutEditor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenHudEditorMixin {
    @Inject(method="mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z",at=@At("HEAD"),cancellable=true)
    private void nexus$beginHudDrag(MouseButtonEvent event,boolean doubleClick,CallbackInfoReturnable<Boolean> cir) {
        if(HudLayoutEditor.mouseClicked(event.x(),event.y(),event.button())) cir.setReturnValue(true);
    }
    @Inject(method="mouseScrolled(DDDD)Z",at=@At("HEAD"),cancellable=true)
    private void nexus$adjustHandDepth(double mouseX,double mouseY,double scrollX,double scrollY,CallbackInfoReturnable<Boolean> cir) {
        if(HudLayoutEditor.mouseScrolled(mouseX,mouseY,scrollY)) cir.setReturnValue(true);
    }
}
