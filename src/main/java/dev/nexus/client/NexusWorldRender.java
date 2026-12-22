package dev.nexus.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.nexus.client.mixin.RenderPipelinesInvoker;
import dev.nexus.client.mixin.RenderTypeInvoker;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.BlockOutlineRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class NexusWorldRender {
    private static final int SEGMENTS = 64;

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
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> {
            renderChinaHat(context);
            renderHitColor(context);
        });
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register(NexusWorldRender::renderBlockOverlay);
    }

    private static boolean renderBlockOverlay(WorldRenderContext context,
                                              BlockOutlineRenderState outline) {
        if (!ClientModules.isEnabled("BlockOverlay")) return true;
        var consumers = context.consumers();
        PoseStack matrices = context.matrices();
        if (consumers == null || matrices == null || outline == null || outline.shape().isEmpty()) return true;

        Minecraft client = Minecraft.getInstance();
        Camera camera = context.gameRenderer().getMainCamera();
        Vec3 cameraPosition = camera.position();
        BlockPos pos = outline.pos();
        int fillColor = withAlpha(ClientModules.getThemeEndColor(),
                ClientModules.getBlockOverlayOpacity());
        VertexConsumer fill = consumers.getBuffer(RenderTypes.debugFilledBox());

        matrices.pushPose();
        try {
            matrices.translate(pos.getX() - cameraPosition.x,
                    pos.getY() - cameraPosition.y,
                    pos.getZ() - cameraPosition.z);
            Matrix4f matrix = matrices.last().pose();
            outline.shape().forAllBoxes((x1, y1, z1, x2, y2, z2) ->
                    drawBox(fill, matrix, x1, y1, z1, x2, y2, z2, fillColor));
        } finally {
            matrices.popPose();
        }
        // Keep vanilla's crisp edge outline on top of the tinted fill.
        return true;
    }

    private static void renderHitColor(WorldRenderContext context) {
        if (!ClientModules.isEnabled("HitColor")) return;
        int alpha = ClientModules.getHitColorAlpha();
        if (alpha <= 0) return;

        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;
        Entity target = client.level.getEntity(ClientModules.getHitEntityId());
        if (target == null || target.isRemoved()) return;

        var consumers = context.consumers();
        PoseStack matrices = context.matrices();
        if (consumers == null || matrices == null) return;

        Camera camera = context.gameRenderer().getMainCamera();
        Vec3 cameraPosition = camera.position();
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 interpolated = target.getPosition(partialTick);
        AABB worldBox = target.getBoundingBox();
        AABB localBox = new AABB(
                worldBox.minX - target.getX() - 0.025,
                worldBox.minY - target.getY() - 0.025,
                worldBox.minZ - target.getZ() - 0.025,
                worldBox.maxX - target.getX() + 0.025,
                worldBox.maxY - target.getY() + 0.025,
                worldBox.maxZ - target.getZ() + 0.025
        );

        VertexConsumer fill = consumers.getBuffer(RenderTypes.debugFilledBox());
        int color = withAlpha(ClientModules.getThemeEndColor(), alpha);

        matrices.pushPose();
        try {
            matrices.translate(interpolated.x - cameraPosition.x,
                    interpolated.y - cameraPosition.y,
                    interpolated.z - cameraPosition.z);
            drawBox(fill, matrices.last().pose(),
                    localBox.minX, localBox.minY, localBox.minZ,
                    localBox.maxX, localBox.maxY, localBox.maxZ, color);
        } finally {
            matrices.popPose();
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
    }

    private static void drawBox(VertexConsumer consumer, Matrix4f matrix,
                                double minX, double minY, double minZ,
                                double maxX, double maxY, double maxZ, int color) {
        float x0 = (float)minX, y0 = (float)minY, z0 = (float)minZ;
        float x1 = (float)maxX, y1 = (float)maxY, z1 = (float)maxZ;

        addQuad(consumer, matrix, x0,y0,z0,color, x1,y0,z0,color, x1,y0,z1,color, x0,y0,z1,color);
        addQuad(consumer, matrix, x0,y1,z0,color, x0,y1,z1,color, x1,y1,z1,color, x1,y1,z0,color);
        addQuad(consumer, matrix, x0,y0,z0,color, x0,y1,z0,color, x1,y1,z0,color, x1,y0,z0,color);
        addQuad(consumer, matrix, x1,y0,z1,color, x1,y1,z1,color, x0,y1,z1,color, x0,y0,z1,color);
        addQuad(consumer, matrix, x0,y0,z1,color, x0,y1,z1,color, x0,y1,z0,color, x0,y0,z0,color);
        addQuad(consumer, matrix, x1,y0,z0,color, x1,y1,z0,color, x1,y1,z1,color, x1,y0,z1,color);
    }

    private static void renderChinaHat(WorldRenderContext context) {
        if (!ClientModules.isEnabled("ChinaHat")) return;

        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || !player.isAlive()) return;
        if (client.options.getCameraType().isFirstPerson()) return;

        var consumers = context.consumers();
        PoseStack matrices = context.matrices();
        if (consumers == null || matrices == null) return;

        Camera camera = context.gameRenderer().getMainCamera();
        Vec3 cameraPosition = camera.position();
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 playerPosition = player.getPosition(partialTick);

        matrices.pushPose();
        try {
            // Position the brim just above the player's head instead of cutting through it.
            matrices.translate(
                    playerPosition.x - cameraPosition.x,
                    playerPosition.y + player.getBbHeight() + 0.08 - cameraPosition.y,
                    playerPosition.z - cameraPosition.z
            );

            Matrix4f matrix = matrices.last().pose();
            VertexConsumer hat = consumers.getBuffer(CHINA_HAT_RENDER_TYPE);

            // One continuous, shallow conical silhouette: no separate tall spike
            // sitting on a flat disk. The ring profile rounds the crown into the brim.
            final float[] radii = {0.055F, 0.20F, 0.43F, 0.66F, 0.86F};
            final float[] heights = {0.305F, 0.275F, 0.205F, 0.105F, 0.005F};

            int themeStart = forceOpaque(ClientModules.getThemeStartColor());
            int themeEnd = forceOpaque(ClientModules.getThemeEndColor());
            int darkStart = shade(themeStart, 0.56F);
            int darkEnd = shade(themeEnd, 0.56F);

            // Top surface: concentric rings are joined into smooth, solid quads.
            for (int ring = 0; ring < radii.length - 1; ring++) {
                float innerRadius = radii[ring];
                float outerRadius = radii[ring + 1];
                float innerY = heights[ring];
                float outerY = heights[ring + 1];

                for (int i = 0; i < SEGMENTS; i++) {
                    float a0 = angle(i);
                    float a1 = angle(i + 1);
                    float x0 = (float)Math.cos(a0);
                    float z0 = (float)Math.sin(a0);
                    float x1 = (float)Math.cos(a1);
                    float z1 = (float)Math.sin(a1);

                    float angle0 = i / (float)SEGMENTS;
                    float angle1 = (i + 1) / (float)SEGMENTS;
                    float bandTint = ring / (float)(radii.length - 1);
                    int c00 = blend(themeStart, themeEnd, 0.18F + angle0 * 0.34F + bandTint * 0.22F);
                    int c01 = blend(themeStart, themeEnd, 0.18F + angle1 * 0.34F + bandTint * 0.22F);
                    int c10 = blend(c00, darkStart, 0.10F + bandTint * 0.14F);
                    int c11 = blend(c01, darkEnd, 0.10F + bandTint * 0.14F);

                    addQuad(hat, matrix,
                            x0 * innerRadius, innerY, z0 * innerRadius, c00,
                            x0 * outerRadius, outerY, z0 * outerRadius, c10,
                            x1 * outerRadius, outerY, z1 * outerRadius, c11,
                            x1 * innerRadius, innerY, z1 * innerRadius, c01);
                }
            }

            // Dark underside closes the brim so it does not look paper-thin from below.
            final float undersideDrop = 0.026F;
            for (int ring = 2; ring < radii.length - 1; ring++) {
                float innerRadius = radii[ring];
                float outerRadius = radii[ring + 1];
                float innerY = heights[ring] - undersideDrop;
                float outerY = heights[ring + 1] - undersideDrop;

                for (int i = 0; i < SEGMENTS; i++) {
                    float a0 = angle(i);
                    float a1 = angle(i + 1);
                    float x0 = (float)Math.cos(a0);
                    float z0 = (float)Math.sin(a0);
                    float x1 = (float)Math.cos(a1);
                    float z1 = (float)Math.sin(a1);

                    int c0 = blend(darkStart, darkEnd, i / (float)SEGMENTS);
                    int c1 = blend(darkStart, darkEnd, (i + 1) / (float)SEGMENTS);

                    addQuad(hat, matrix,
                            x0 * innerRadius, innerY, z0 * innerRadius, c0,
                            x1 * innerRadius, innerY, z1 * innerRadius, c1,
                            x1 * outerRadius, outerY, z1 * outerRadius, c1,
                            x0 * outerRadius, outerY, z0 * outerRadius, c0);
                }
            }

            // Rounded, slightly thicker outside edge.
            final float edgeRadius = radii[radii.length - 1];
            final float edgeY = heights[heights.length - 1];
            final float edgeThickness = 0.035F;
            int edgeColor = shade(themeEnd, 0.48F);

            for (int i = 0; i < SEGMENTS; i++) {
                float a0 = angle(i);
                float a1 = angle(i + 1);
                float x0 = (float)Math.cos(a0);
                float z0 = (float)Math.sin(a0);
                float x1 = (float)Math.cos(a1);
                float z1 = (float)Math.sin(a1);

                addQuad(hat, matrix,
                        x0 * edgeRadius, edgeY, z0 * edgeRadius, edgeColor,
                        x1 * edgeRadius, edgeY, z1 * edgeRadius, edgeColor,
                        x1 * edgeRadius, edgeY - edgeThickness, z1 * edgeRadius, edgeColor,
                        x0 * edgeRadius, edgeY - edgeThickness, z0 * edgeRadius, edgeColor);
            }
        } finally {
            matrices.popPose();
        }
    }

    private static float angle(int segment) {
        return (float)(Math.PI * 2.0 * segment / SEGMENTS);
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
