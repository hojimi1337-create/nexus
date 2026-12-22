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
    private static final int SEGMENTS = 48;

    private NexusWorldRender() {}

    public static void register() {
        // This stage is intended for debug-style world overlays and line/shape rendering.
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(NexusWorldRender::renderChinaHat);
    }

    private static void renderChinaHat(WorldRenderContext context) {
        if (!ClientModules.isEnabled("ChinaHat")) return;

        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || !player.isAlive()) return;

        var consumers = context.consumers();
        PoseStack matrices = context.matrices();
        if (consumers == null || matrices == null) return;

        Camera camera = context.gameRenderer().getMainCamera();
        Vec3 cameraPosition = camera.position();

        matrices.pushPose();
        try {
            // World-render vertices must be camera-relative.
            matrices.translate(
                    player.getX() - cameraPosition.x,
                    player.getY() + player.getBbHeight() + 0.08 - cameraPosition.y,
                    player.getZ() - cameraPosition.z
            );

            Matrix4f matrix = matrices.last().pose();
            // The debug triangle fan targets the main world framebuffer.
            // RenderTypes.lines() targets the item-entity framebuffer in 1.21.11.
            VertexConsumer fan = consumers.getBuffer(RenderTypes.debugTriangleFan());

            float radius = 0.64F;
            float peak = 0.30F;
            float rotation = (System.nanoTime() % 12_000_000_000L)
                    / 12_000_000_000.0F * (float)(Math.PI * 2.0);

            int startColor = ClientModules.getThemeStartColor();
            int endColor = ClientModules.getThemeEndColor();

            // First vertex is the cone tip; subsequent vertices form its circular brim.
            fan.addVertex(matrix, 0.0F, peak, 0.0F).setColor(startColor);
            for (int i = 0; i <= SEGMENTS; i++) {
                float angle = rotation + (float)(Math.PI * 2.0 * i / SEGMENTS);
                float x = (float)Math.cos(angle) * radius;
                float z = (float)Math.sin(angle) * radius;
                int color = blend(startColor, endColor, i / (float)SEGMENTS);
                fan.addVertex(matrix, x, 0.0F, z).setColor(color);
            }
        } finally {
            matrices.popPose();
        }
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
