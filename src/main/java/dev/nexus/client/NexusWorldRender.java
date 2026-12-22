package dev.nexus.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import dev.nexus.client.mixin.RenderPipelinesInvoker;
import dev.nexus.client.mixin.RenderTypeInvoker;

public final class NexusWorldRender {
    private static final int SEGMENTS = 64;

    /*
     * Unlike the vanilla debug quad pipeline, this pipeline has no alpha blending
     * and keeps depth writes enabled. The hat is therefore an opaque surface and
     * correctly hides geometry behind it.
     */
    private static final RenderPipeline CHINA_HAT_PIPELINE =
            RenderPipelinesInvoker.nexus$register(
                    RenderPipeline.builder()
                            .withLocation(Identifier.fromNamespaceAndPath(
                                    NexusClient.MOD_ID, "pipeline/china_hat_solid"))
                            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                            .withVertexShader("core/position_color")
                            .withFragmentShader("core/position_color")
                            .withCull(false)
                            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                            .build()
            );

    private static final RenderType CHINA_HAT_RENDER_TYPE =
            RenderTypeInvoker.nexus$create(
                    "nexus_china_hat_solid",
                    RenderSetup.builder(CHINA_HAT_PIPELINE).createRenderSetup()
            );

    private NexusWorldRender() {}

    public static void register() {
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(NexusWorldRender::renderChinaHat);
    }

    private static void renderChinaHat(WorldRenderContext context) {
        if (!ClientModules.isEnabled("ChinaHat")) return;

        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || !player.isAlive()) return;

        // A cosmetic hat should not cover the player's view in first person.
        if (client.options.getCameraType().isFirstPerson()) return;

        var consumers = context.consumers();
        PoseStack matrices = context.matrices();
        if (consumers == null || matrices == null) return;

        Camera camera = context.gameRenderer().getMainCamera();
        Vec3 cameraPosition = camera.position();

        // Use the same partial tick as the world camera to avoid positional jitter.
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 playerPosition = player.getPosition(partialTick);

        matrices.pushPose();
        try {
            matrices.translate(
                    playerPosition.x - cameraPosition.x,
                    playerPosition.y + player.getBbHeight() - cameraPosition.y + 0.035,
                    playerPosition.z - cameraPosition.z
            );

            Matrix4f matrix = matrices.last().pose();
            VertexConsumer hat = consumers.getBuffer(CHINA_HAT_RENDER_TYPE);

            final float brimRadius = 0.74F;
            final float coneBaseRadius = 0.405F;
            final float brimEdgeY = -0.025F;
            final float brimCenterY = 0.018F;

            int themeStart = forceOpaque(ClientModules.getThemeStartColor());
            int themeEnd = forceOpaque(ClientModules.getThemeEndColor());
            int shadedStart = shade(themeStart, 0.78F);
            int shadedEnd = shade(themeEnd, 0.78F);

            // Slightly curved, fully filled brim. The centre sits a little higher
            // than the outside edge, so it reads as a hat rather than a flat ring.
            for (int i = 0; i < SEGMENTS; i++) {
                float a0 = angle(i);
                float a1 = angle(i + 1);
                float x0 = (float)Math.cos(a0);
                float z0 = (float)Math.sin(a0);
                float x1 = (float)Math.cos(a1);
                float z1 = (float)Math.sin(a1);

                float t0 = i / (float)SEGMENTS;
                float t1 = (i + 1) / (float)SEGMENTS;
                int c0 = blend(themeStart, themeEnd, t0);
                int c1 = blend(themeStart, themeEnd, t1);

                addTriangle(hat, matrix,
                        0.0F, brimCenterY, 0.0F, shadedStart,
                        x0 * brimRadius, brimEdgeY, z0 * brimRadius, c0,
                        x1 * brimRadius, brimEdgeY, z1 * brimRadius, c1);
            }

            // Narrow dark rim around the edge gives the brim a clean silhouette.
            final float rimInner = brimRadius - 0.035F;
            for (int i = 0; i < SEGMENTS; i++) {
                float a0 = angle(i);
                float a1 = angle(i + 1);
                float x0 = (float)Math.cos(a0), z0 = (float)Math.sin(a0);
                float x1 = (float)Math.cos(a1), z1 = (float)Math.sin(a1);
                addQuad(hat, matrix,
                        x0 * rimInner, brimEdgeY + 0.001F, z0 * rimInner, shadedStart,
                        x0 * brimRadius, brimEdgeY - 0.004F, z0 * brimRadius, shadedEnd,
                        x1 * brimRadius, brimEdgeY - 0.004F, z1 * brimRadius, shadedEnd,
                        x1 * rimInner, brimEdgeY + 0.001F, z1 * rimInner, shadedStart);
            }

            // Curved crown built from stacked rings instead of a single sharp cone.
            // This makes the silhouette softer and avoids the flat-disc appearance.
            final float[] ringRadii = {0.11F, 0.255F, coneBaseRadius};
            final float[] ringHeights = {0.345F, 0.225F, 0.055F};

            for (int i = 0; i < SEGMENTS; i++) {
                float a0 = angle(i);
                float a1 = angle(i + 1);
                float x0 = (float)Math.cos(a0), z0 = (float)Math.sin(a0);
                float x1 = (float)Math.cos(a1), z1 = (float)Math.sin(a1);

                // Tip to first ring.
                addTriangle(hat, matrix,
                        0.0F, 0.445F, 0.0F, themeStart,
                        x0 * ringRadii[0], ringHeights[0], z0 * ringRadii[0], themeStart,
                        x1 * ringRadii[0], ringHeights[0], z1 * ringRadii[0], themeEnd);

                // Two curved bands down the crown.
                for (int band = 0; band < ringRadii.length - 1; band++) {
                    int topColor0 = blend(themeStart, themeEnd, band * 0.28F + i / (float)SEGMENTS * 0.18F);
                    int topColor1 = blend(themeStart, themeEnd, band * 0.28F + (i + 1) / (float)SEGMENTS * 0.18F);
                    int bottomColor0 = blend(themeStart, themeEnd, (band + 1) * 0.28F + i / (float)SEGMENTS * 0.18F);
                    int bottomColor1 = blend(themeStart, themeEnd, (band + 1) * 0.28F + (i + 1) / (float)SEGMENTS * 0.18F);

                    addQuad(hat, matrix,
                            x0 * ringRadii[band], ringHeights[band], z0 * ringRadii[band], topColor0,
                            x0 * ringRadii[band + 1], ringHeights[band + 1], z0 * ringRadii[band + 1], bottomColor0,
                            x1 * ringRadii[band + 1], ringHeights[band + 1], z1 * ringRadii[band + 1], bottomColor1,
                            x1 * ringRadii[band], ringHeights[band], z1 * ringRadii[band], topColor1);
                }
            }

            // A slim band at the crown base visually joins the cone to the brim.
            final float bandInner = coneBaseRadius - 0.018F;
            final float bandOuter = coneBaseRadius + 0.012F;
            for (int i = 0; i < SEGMENTS; i++) {
                float a0 = angle(i), a1 = angle(i + 1);
                float x0 = (float)Math.cos(a0), z0 = (float)Math.sin(a0);
                float x1 = (float)Math.cos(a1), z1 = (float)Math.sin(a1);
                addQuad(hat, matrix,
                        x0 * bandInner, 0.052F, z0 * bandInner, shadedStart,
                        x0 * bandOuter, 0.052F, z0 * bandOuter, shadedEnd,
                        x1 * bandOuter, 0.052F, z1 * bandOuter, shadedEnd,
                        x1 * bandInner, 0.052F, z1 * bandInner, shadedStart);
            }
        } finally {
            matrices.popPose();
        }
    }

    private static float angle(int segment) {
        return (float)(Math.PI * 2.0 * segment / SEGMENTS);
    }

    private static void addTriangle(VertexConsumer consumer, Matrix4f matrix,
                                    float x0, float y0, float z0, int c0,
                                    float x1, float y1, float z1, int c1,
                                    float x2, float y2, float z2, int c2) {
        consumer.addVertex(matrix, x0, y0, z0).setColor(c0);
        consumer.addVertex(matrix, x1, y1, z1).setColor(c1);
        consumer.addVertex(matrix, x2, y2, z2).setColor(c2);
        // Repeat the last vertex to encode a triangle in the QUADS buffer.
        consumer.addVertex(matrix, x2, y2, z2).setColor(c2);
    }

    private static void addQuad(VertexConsumer consumer, Matrix4f matrix,
                                float x0, float y0, float z0, int c0,
                                float x1, float y1, float z1, int c1,
                                float x2, float y2, float z2, int c2,
                                float x3, float y3, float z3, int c3) {
        consumer.addVertex(matrix, x0, y0, z0).setColor(c0);
        consumer.addVertex(matrix, x1, y1, z1).setColor(c1);
        consumer.addVertex(matrix, x2, y2, z2).setColor(c2);
        consumer.addVertex(matrix, x3, y3, z3).setColor(c3);
    }

    private static int forceOpaque(int color) {
        return 0xFF000000 | (color & 0x00FFFFFF);
    }

    private static int shade(int color, float factor) {
        int r = Math.round(((color >>> 16) & 255) * factor);
        int g = Math.round(((color >>> 8) & 255) * factor);
        int b = Math.round((color & 255) * factor);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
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
