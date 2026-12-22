package dev.nexus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class NexusWorldRender {
    private static final int SEGMENTS = 64;

    private NexusWorldRender() {}

    public static void register() {
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(NexusWorldRender::renderChinaHat);
    }

    private static void renderChinaHat(WorldRenderContext context) {
        if (!ClientModules.isEnabled("ChinaHat")) return;

        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || !player.isAlive()) return;

        // Never draw the local cosmetic over the first-person camera.
        if (client.options.getCameraType().isFirstPerson()) return;

        var consumers = context.consumers();
        PoseStack matrices = context.matrices();
        if (consumers == null || matrices == null) return;

        Camera camera = context.gameRenderer().getMainCamera();
        Vec3 cameraPosition = camera.position();

        // Match the exact interpolation used by the world camera to prevent tick jitter.
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 playerPosition = player.getPosition(partialTick);

        matrices.pushPose();
        try {
            matrices.translate(
                    playerPosition.x - cameraPosition.x,
                    playerPosition.y + player.getBbHeight() - cameraPosition.y + 0.015,
                    playerPosition.z - cameraPosition.z
            );

            Matrix4f matrix = matrices.last().pose();
            VertexConsumer quads = consumers.getBuffer(RenderTypes.debugQuads());

            final float coneRadius = 0.43F;
            final float brimRadius = 0.72F;
            final float coneHeight = 0.36F;
            final float brimY = 0.0F;
            final float coneBaseY = 0.035F;

            int startColor = ClientModules.getThemeStartColor();
            int endColor = ClientModules.getThemeEndColor();
            float rotation = (System.nanoTime() % 16_000_000_000L)
                    / 16_000_000_000.0F * (float)(Math.PI * 2.0);

            for (int i = 0; i < SEGMENTS; i++) {
                float a0 = rotation + (float)(Math.PI * 2.0 * i / SEGMENTS);
                float a1 = rotation + (float)(Math.PI * 2.0 * (i + 1) / SEGMENTS);

                float x0 = (float)Math.cos(a0);
                float z0 = (float)Math.sin(a0);
                float x1 = (float)Math.cos(a1);
                float z1 = (float)Math.sin(a1);

                int c0 = blend(startColor, endColor, i / (float)SEGMENTS);
                int c1 = blend(startColor, endColor, (i + 1) / (float)SEGMENTS);

                // Opaque brim disk: each segment is a degenerate quad/triangle.
                addQuad(quads, matrix,
                        0.0F, brimY, 0.0F,
                        x0 * brimRadius, brimY, z0 * brimRadius,
                        x1 * brimRadius, brimY, z1 * brimRadius,
                        0.0F, brimY, 0.0F,
                        c0, c0, c1, c1);

                // A thin colored outer rim gives the brim a crisp silhouette.
                float innerRadius = brimRadius - 0.035F;
                addQuad(quads, matrix,
                        x0 * innerRadius, brimY + 0.002F, z0 * innerRadius,
                        x0 * brimRadius, brimY + 0.002F, z0 * brimRadius,
                        x1 * brimRadius, brimY + 0.002F, z1 * brimRadius,
                        x1 * innerRadius, brimY + 0.002F, z1 * innerRadius,
                        startColor, endColor, endColor, startColor);

                // Four-vertex cone faces. Repeated tip vertices form a clean triangle per segment.
                addQuad(quads, matrix,
                        0.0F, coneHeight, 0.0F,
                        x0 * coneRadius, coneBaseY, z0 * coneRadius,
                        x1 * coneRadius, coneBaseY, z1 * coneRadius,
                        0.0F, coneHeight, 0.0F,
                        startColor, c0, c1, startColor);
            }
        } finally {
            matrices.popPose();
        }
    }

    private static void addQuad(VertexConsumer consumer, Matrix4f matrix,
                                 float x0, float y0, float z0,
                                 float x1, float y1, float z1,
                                 float x2, float y2, float z2,
                                 float x3, float y3, float z3,
                                 int c0, int c1, int c2, int c3) {
        consumer.addVertex(matrix, x0, y0, z0).setColor(c0);
        consumer.addVertex(matrix, x1, y1, z1).setColor(c1);
        consumer.addVertex(matrix, x2, y2, z2).setColor(c2);
        consumer.addVertex(matrix, x3, y3, z3).setColor(c3);
    }

    private static int blend(int first, int second, float amount) {
        float t = Math.max(0.0F, Math.min(1.0F, amount));
        int a = (first >>> 24) & 255;
        int r = (first >>> 16) & 255;
        int g = (first >>> 8) & 255;
        int b = first & 255;

        int a2 = (second >>> 24) & 255;
        int r2 = (second >>> 16) & 255;
        int g2 = (second >>> 8) & 255;
        int b2 = second & 255;

        int outA = Math.round(a + (a2 - a) * t);
        int outR = Math.round(r + (r2 - r) * t);
        int outG = Math.round(g + (g2 - g) * t);
        int outB = Math.round(b + (b2 - b) * t);
        return (outA << 24) | (outR << 16) | (outG << 8) | outB;
    }
}
