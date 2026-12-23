package dev.nexus.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nexus.client.ClientModules;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class HandPositionMixin {
    @Inject(
            method = "renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/player/LocalPlayer;I)V",
            at = @At("HEAD"),
            require = 1
    )
    private void nexus$pushHandOffset(float frameInterp, PoseStack poseStack,
                                      SubmitNodeCollector submitNodeCollector, LocalPlayer player,
                                      int lightCoords, CallbackInfo ci) {
        poseStack.pushPose();
        poseStack.translate(ClientModules.getHandOffsetX(), ClientModules.getHandOffsetY(),
                ClientModules.getHandOffsetZ());
    }

    @Inject(
            method = "renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/player/LocalPlayer;I)V",
            at = @At("RETURN"),
            require = 1
    )
    private void nexus$popHandOffset(float frameInterp, PoseStack poseStack,
                                     SubmitNodeCollector submitNodeCollector, LocalPlayer player,
                                     int lightCoords, CallbackInfo ci) {
        poseStack.popPose();
    }
}
