package dev.nexus.client.mixin;

import com.mojang.math.Axis;
import dev.nexus.client.ClientModules;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import org.joml.Quaternionfc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemPhysicMixin {
    @ModifyArg(
            method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionfc;)V"
            ),
            index = 0
    )
    private Quaternionfc nexus$layDroppedItems(Quaternionfc vanillaRotation) {
        if (!ClientModules.isEnabled("ItemPhysic")) return vanillaRotation;
        return Axis.XP.rotationDegrees(90.0F).mul(vanillaRotation);
    }
}
