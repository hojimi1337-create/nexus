package dev.nexus.client.mixin;

import dev.nexus.client.OverlayAnimations;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
public abstract class TabAnimationMixin {
    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;ILnet/minecraft/world/scores/Scoreboard;Lnet/minecraft/world/scores/Objective;)V", at = @At("HEAD"))
    private void nexus$slideTab(GuiGraphics graphics, int screenWidth, Scoreboard scoreboard,
                                Objective objective, CallbackInfo ci) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0F, OverlayAnimations.tabOffset());
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;ILnet/minecraft/world/scores/Scoreboard;Lnet/minecraft/world/scores/Objective;)V", at = @At("RETURN"))
    private void nexus$restoreTab(GuiGraphics graphics, int screenWidth, Scoreboard scoreboard,
                                  Objective objective, CallbackInfo ci) {
        graphics.pose().popMatrix();
    }
}
