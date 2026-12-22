package dev.nexus.client.mixin;

import dev.nexus.client.HudLayoutEditor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ChatHudOverlayMixin {
    @Inject(method="render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",at=@At("RETURN"))
    private void nexus$renderHudEditor(GuiGraphics graphics,int mouseX,int mouseY,float delta,CallbackInfo ci) {
        if((Object)this instanceof ChatScreen) HudLayoutEditor.render(graphics,Minecraft.getInstance());
    }
}
