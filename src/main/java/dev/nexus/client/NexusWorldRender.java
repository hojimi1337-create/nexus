package dev.nexus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class NexusWorldRender {
    private static final int SEGMENTS = 32;
    private NexusWorldRender() {}

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(NexusWorldRender::renderChinaHat);
    }

    private static void renderChinaHat(WorldRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || !ClientModules.isEnabled("ChinaHat")) return;

        Camera camera = context.gameRenderer().getMainCamera();
        Vec3 cameraPosition = camera.position();
        PoseStack matrices = context.matrices();
        matrices.pushPose();
        matrices.translate(player.getX() - cameraPosition.x,
                player.getY() + player.getBbHeight() - cameraPosition.y + 0.08,
                player.getZ() - cameraPosition.z);

        Matrix4f matrix = matrices.last().pose();
        VertexConsumer lines = context.consumers().getBuffer(RenderTypes.lines());
        float radius = 0.66F;
        float topY = 0.36F;
        float rotation = (System.currentTimeMillis() % 12000L) / 12000.0F * (float)(Math.PI * 2.0);
        int startColor = ClientModules.getThemeStartColor();
        int endColor = ClientModules.getThemeEndColor();

        for (int i = 0; i < SEGMENTS; i++) {
            float a0 = rotation + (float)(Math.PI * 2.0 * i / SEGMENTS);
            float a1 = rotation + (float)(Math.PI * 2.0 * (i + 1) / SEGMENTS);
            float x0 = (float)Math.cos(a0) * radius, z0 = (float)Math.sin(a0) * radius;
            float x1 = (float)Math.cos(a1) * radius, z1 = (float)Math.sin(a1) * radius;
            int color = (i & 1) == 0 ? startColor : endColor;
            addLine(lines, matrix, x0, 0, z0, x1, 0, z1, color);
            if ((i & 1) == 0) addLine(lines, matrix, x0, 0, z0, 0, topY, 0, color);
        }
        addLine(lines, matrix, 0, topY, 0,
                (float)Math.cos(rotation) * radius, 0,
                (float)Math.sin(rotation) * radius, startColor);
        matrices.popPose();
    }

    private static void addLine(VertexConsumer consumer, Matrix4f matrix,
                                float x1, float y1, float z1,
                                float x2, float y2, float z2, int color) {
        consumer.addVertex(matrix, x1, y1, z1).setColor(color).setNormal(0, 1, 0);
        consumer.addVertex(matrix, x2, y2, z2).setColor(color).setNormal(0, 1, 0);
    }
}
