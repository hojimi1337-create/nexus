package dev.nexus.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nexus.client.ClientModules;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class HandPositionMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void nexus$pushIndividualHandOffset(AbstractClientPlayer player, float partialTick,
                                                float pitch, InteractionHand hand, float swingProgress,
                                                ItemStack item, float equippedProgress, PoseStack poseStack,
                                                SubmitNodeCollector nodeCollector, int packedLight,
                                                CallbackInfo ci) {
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND
                ? player.getMainArm()
                : player.getMainArm().getOpposite();
        poseStack.pushPose();
        poseStack.translate(
                ClientModules.getHandOffsetX(arm),
                ClientModules.getHandOffsetY(arm),
                ClientModules.getHandOffsetZ(arm)
        );
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void nexus$popIndividualHandOffset(AbstractClientPlayer player, float partialTick,
                                               float pitch, InteractionHand hand, float swingProgress,
                                               ItemStack item, float equippedProgress, PoseStack poseStack,
                                               SubmitNodeCollector nodeCollector, int packedLight,
                                               CallbackInfo ci) {
        poseStack.popPose();
    }
}
