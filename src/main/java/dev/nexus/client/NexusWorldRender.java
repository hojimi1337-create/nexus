package dev.nexus.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.platform.DepthTestFunction;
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

    // Use Minecraft's stable built-in quad layer for visible translucent world effects.
    private static final RenderType CHINA_HAT_RENDER_TYPE = RenderTypes.debugQuads();

    private static final RenderType VISUAL_EFFECTS_RENDER_TYPE = RenderTypes.debugQuads();

    private static final RenderPipeline TARGET_ESP_PIPELINE =
            RenderPipelinesInvoker.nexus$register(
                    RenderPipeline.builder()
                            .withLocation(Identifier.fromNamespaceAndPath(
                                    NexusClient.MOD_ID, "pipeline/target_esp"))
                            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                            .withVertexShader("core/position_color")
                            .withFragmentShader("core/position_color")
                            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                            .withCull(false)
                            .withBlend(BlendFunction.TRANSLUCENT)
                            .withDepthWrite(false)
                            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                            .build()
            );

    private static final RenderType TARGET_ESP_RENDER_TYPE =
            RenderTypeInvoker.nexus$create(
                    "nexus_target_esp_overlay",
                    RenderSetup.builder(TARGET_ESP_PIPELINE).sortOnUpload().createRenderSetup()
            );

    private static final RenderPipeline BLOCK_ESP_PIPELINE =
            RenderPipelinesInvoker.nexus$register(
                    RenderPipeline.builder()
                            .withLocation(Identifier.fromNamespaceAndPath(
                                    NexusClient.MOD_ID, "pipeline/block_esp"))
                            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                            .withVertexShader("core/position_color")
                            .withFragmentShader("core/position_color")
                            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                            .withCull(false)
                            .withBlend(BlendFunction.TRANSLUCENT)
                            .withDepthWrite(false)
                            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                            .build()
            );

    private static final RenderType BLOCK_ESP_RENDER_TYPE =
            RenderTypeInvoker.nexus$create(
                    "nexus_block_esp_overlay",
                    RenderSetup.builder(BLOCK_ESP_PIPELINE).sortOnUpload().createRenderSetup()
            );

    private static final RenderPipeline CUSTOM_SKY_PIPELINE =
            RenderPipelinesInvoker.nexus$register(
                    RenderPipeline.builder()
                            .withLocation(Identifier.fromNamespaceAndPath(
                                    NexusClient.MOD_ID, "pipeline/custom_sky"))
                            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                            .withVertexShader("core/position_color")
                            .withFragmentShader("core/position_color")
                            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                            .withCull(false)
                            .withoutBlend()
                            .withDepthWrite(false)
                            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                            .build()
            );

    private static final RenderType CUSTOM_SKY_RENDER_TYPE =
            RenderTypeInvoker.nexus$create(
                    "nexus_custom_sky",
                    RenderSetup.builder(CUSTOM_SKY_PIPELINE).createRenderSetup()
            );

    private NexusWorldRender() {}

    static RenderType getSharedVisualRenderType() {
        return CHINA_HAT_RENDER_TYPE;
    }

    static RenderType getVisualEffectsRenderType() {
        return VISUAL_EFFECTS_RENDER_TYPE;
    }

    static RenderType getTargetEspRenderType() {
        return TARGET_ESP_RENDER_TYPE;
    }

    public static void register() {
        WorldRenderEvents.BEFORE_ENTITIES.register(NexusWorldRender::renderCustomSky);

        // These effects are overlays: draw them after terrain and translucent layers
        // so water/glass and later world passes cannot hide them.
        WorldRenderEvents.END_MAIN.register(context -> {
            renderChinaHat(context);
            renderHitColor(context);
            renderBlockESP(context);
        });

        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(NexusWorldRender::renderHitBoxes);
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register(NexusWorldRender::renderBlockOverlay);
    }

    private static void renderCustomSky(WorldRenderContext context) {
        if (!ClientModules.isEnabled("CustomSky")) return;

        var consumers = context.consumers();
        PoseStack matrices = context.matrices();
        if (consumers == null || matrices == null) return;

        VertexConsumer sky = consumers.getBuffer(CUSTOM_SKY_RENDER_TYPE);
        Matrix4f matrix = matrices.last().pose();
        Minecraft client = Minecraft.getInstance();
        final float radius = Math.max(128.0F,
                Math.min(768.0F, client.options.renderDistance().get() * 16.0F + 64.0F));
        final int bands = 12;
        final int segments = 64;
        final double halfPi = Math.PI * 0.5;

        for (int band = 0; band < bands; band++) {
            float lower = (float)(band / (double)bands * halfPi);
            float upper = (float)((band + 1) / (double)bands * halfPi);
            int lowerColor = customSkyColor(band / (float)bands);
            int upperColor = customSkyColor((band + 1) / (float)bands);
            float lowerHorizontal = (float)Math.cos(lower) * radius;
            float upperHorizontal = (float)Math.cos(upper) * radius;
            float lowerY = (float)Math.sin(lower) * radius;
            float upperY = (float)Math.sin(upper) * radius;

            for (int segment = 0; segment < segments; segment++) {
                float angle0 = (float)(Math.PI * 2.0 * segment / segments);
                float angle1 = (float)(Math.PI * 2.0 * (segment + 1) / segments);
                float cos0 = (float)Math.cos(angle0), sin0 = (float)Math.sin(angle0);
                float cos1 = (float)Math.cos(angle1), sin1 = (float)Math.sin(angle1);

                addQuad(sky, matrix,
                        cos0 * lowerHorizontal, lowerY, sin0 * lowerHorizontal, lowerColor,
                        cos1 * lowerHorizontal, lowerY, sin1 * lowerHorizontal, lowerColor,
                        cos1 * upperHorizontal, upperY, sin1 * upperHorizontal, upperColor,
                        cos0 * upperHorizontal, upperY, sin0 * upperHorizontal, upperColor);
            }
        }
    }

    private static int customSkyColor(float height) {
        int style = ClientModules.getCustomSkyStyle();
        int horizon = switch (style) {
            case 1 -> 0xFF5DD7DB;
            case 2 -> 0xFFFFC078;
            case 3 -> 0xFF9FFFD0;
            default -> 0xFFFF8CA8;
        };
        int middle = switch (style) {
            case 1 -> 0xFF236DA5;
            case 2 -> 0xFFC44C80;
            case 3 -> 0xFF378E91;
            default -> 0xFF664CBA;
        };
        int zenith = switch (style) {
            case 1 -> 0xFF071A3F;
            case 2 -> 0xFF37245E;
            case 3 -> 0xFF102A48;
            default -> 0xFF11152F;
        };
        float value = Math.max(0.0F, Math.min(1.0F, height));
        return value < 0.52F
                ? blend(horizon, middle, value / 0.52F)
                : blend(middle, zenith, (value - 0.52F) / 0.48F);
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

    private static void renderBlockESP(WorldRenderContext context) {
        if (!ClientModules.isEnabled("BlockESP")) return;

        var targets = BlockESPScanner.getTargets();
        if (targets.isEmpty()) return;

        var consumers = context.consumers();
        PoseStack matrices = context.matrices();
        if (consumers == null || matrices == null) return;

        Camera camera = context.gameRenderer().getMainCamera();
        Vec3 cameraPosition = camera.position();
        VertexConsumer lines = consumers.getBuffer(BLOCK_ESP_RENDER_TYPE);

        for (BlockESPScanner.BlockTarget target : targets) {
            BlockPos pos = target.pos();
            matrices.pushPose();
            try {
                matrices.translate(pos.getX() - cameraPosition.x,
                        pos.getY() - cameraPosition.y,
                        pos.getZ() - cameraPosition.z);
                drawBlockESPBox(lines, matrices.last().pose(), target.color());
            } finally {
                matrices.popPose();
            }
        }
    }

    private static void drawBlockESPBox(VertexConsumer consumer, Matrix4f matrix, int color) {
        float min = 0.025F;
        float max = 0.975F;

        drawBlockESPLine(consumer, matrix, min,min,min, max,min,min, color);
        drawBlockESPLine(consumer, matrix, max,min,min, max,min,max, color);
        drawBlockESPLine(consumer, matrix, max,min,max, min,min,max, color);
        drawBlockESPLine(consumer, matrix, min,min,max, min,min,min, color);

        drawBlockESPLine(consumer, matrix, min,max,min, max,max,min, color);
        drawBlockESPLine(consumer, matrix, max,max,min, max,max,max, color);
        drawBlockESPLine(consumer, matrix, max,max,max, min,max,max, color);
        drawBlockESPLine(consumer, matrix, min,max,max, min,max,min, color);

        drawBlockESPLine(consumer, matrix, min,min,min, min,max,min, color);
        drawBlockESPLine(consumer, matrix, max,min,min, max,max,min, color);
        drawBlockESPLine(consumer, matrix, max,min,max, max,max,max, color);
        drawBlockESPLine(consumer, matrix, min,min,max, min,max,max, color);
    }

    private static void drawBlockESPLine(VertexConsumer consumer, Matrix4f matrix,
                                         float x0, float y0, float z0,
                                         float x1, float y1, float z1, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float dz = z1 - z0;
        float length = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 0.0001F) return;

        float refX = Math.abs(dy) > 0.9F * length ? 1.0F : 0.0F;
        float refY = refX == 0.0F ? 1.0F : 0.0F;
        float refZ = 0.0F;

        float px = dy * refZ - dz * refY;
        float py = dz * refX - dx * refZ;
        float pz = dx * refY - dy * refX;
        float perpendicularLength = (float)Math.sqrt(px * px + py * py + pz * pz);
        if (perpendicularLength < 0.0001F) return;

        float thickness = 0.018F / perpendicularLength;
        px *= thickness;
        py *= thickness;
        pz *= thickness;

        addQuad(consumer, matrix,
                x0 + px,y0 + py,z0 + pz,color,
                x0 - px,y0 - py,z0 - pz,color,
                x1 - px,y1 - py,z1 - pz,color,
                x1 + px,y1 + py,z1 + pz,color);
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

    private static void renderHitBoxes(WorldRenderContext context) {
        if (!ClientModules.isEnabled("HitBox")) return;

        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return;

        var consumers = context.consumers();
        PoseStack matrices = context.matrices();
        if (consumers == null || matrices == null) return;

        Camera camera = context.gameRenderer().getMainCamera();
        Vec3 cameraPosition = camera.position();
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        VertexConsumer lines = consumers.getBuffer(RenderTypes.debugQuads());

        // Limit collection to the nearby world to avoid walking every loaded entity.
        var nearby = client.level.getEntities(
                client.player,
                client.player.getBoundingBox().inflate(64.0),
                entity -> !entity.isRemoved() && !entity.isSpectator()
        );

        for (Entity entity : nearby) {
            AABB worldBox = entity.getBoundingBox();
            Vec3 interpolated = entity.getPosition(partialTick);
            AABB localBox = new AABB(
                    worldBox.minX - entity.getX(), worldBox.minY - entity.getY(),
                    worldBox.minZ - entity.getZ(), worldBox.maxX - entity.getX(),
                    worldBox.maxY - entity.getY(), worldBox.maxZ - entity.getZ()
            );

            int color = entity instanceof net.minecraft.world.entity.player.Player
                    ? 0xFFFF6B9C : 0xFF63D8C8;

            matrices.pushPose();
            try {
                matrices.translate(
                        interpolated.x - cameraPosition.x,
                        interpolated.y - cameraPosition.y,
                        interpolated.z - cameraPosition.z
                );
                drawHitBoxLines(lines, matrices.last().pose(), localBox, color);
            } finally {
                matrices.popPose();
            }
        }
    }

    private static void drawHitBoxLines(VertexConsumer consumer, Matrix4f matrix,
                                        AABB box, int color) {
        float x0 = (float)box.minX, y0 = (float)box.minY, z0 = (float)box.minZ;
        float x1 = (float)box.maxX, y1 = (float)box.maxY, z1 = (float)box.maxZ;

        // Four lower and four upper edges.
        drawHitBoxLine(consumer, matrix, x0, y0, z0, x1, y0, z0, color);
        drawHitBoxLine(consumer, matrix, x1, y0, z0, x1, y0, z1, color);
        drawHitBoxLine(consumer, matrix, x1, y0, z1, x0, y0, z1, color);
        drawHitBoxLine(consumer, matrix, x0, y0, z1, x0, y0, z0, color);
        drawHitBoxLine(consumer, matrix, x0, y1, z0, x1, y1, z0, color);
        drawHitBoxLine(consumer, matrix, x1, y1, z0, x1, y1, z1, color);
        drawHitBoxLine(consumer, matrix, x1, y1, z1, x0, y1, z1, color);
        drawHitBoxLine(consumer, matrix, x0, y1, z1, x0, y1, z0, color);

        // Four vertical edges.
        drawHitBoxLine(consumer, matrix, x0, y0, z0, x0, y1, z0, color);
        drawHitBoxLine(consumer, matrix, x1, y0, z0, x1, y1, z0, color);
        drawHitBoxLine(consumer, matrix, x1, y0, z1, x1, y1, z1, color);
        drawHitBoxLine(consumer, matrix, x0, y0, z1, x0, y1, z1, color);
    }

    private static void drawHitBoxLine(VertexConsumer consumer, Matrix4f matrix,
                                       float x0, float y0, float z0,
                                       float x1, float y1, float z1, int color) {
        float dx = x1 - x0;
        float dz = z1 - z0;
        float length = (float)Math.sqrt(dx * dx + dz * dz);
        float halfWidth = 0.018F;
        float px = length < 0.0001F ? halfWidth : -dz / length * halfWidth;
        float pz = length < 0.0001F ? 0.0F : dx / length * halfWidth;

        // A camera-independent quad strip is reliable across line pipeline formats.
        addQuad(consumer, matrix,
                x0 + px, y0, z0 + pz, color,
                x0 - px, y0, z0 - pz, color,
                x1 - px, y1, z1 - pz, color,
                x1 + px, y1, z1 + pz, color);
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
            // Place the hat slightly above the head. Its shape is one wide,
            // translucent cone: a central peak with straight sloping sides to the brim.
            matrices.translate(
                    playerPosition.x - cameraPosition.x,
                    playerPosition.y + player.getBbHeight() + 0.075 - cameraPosition.y,
                    playerPosition.z - cameraPosition.z
            );

            Matrix4f matrix = matrices.last().pose();
            VertexConsumer hat = consumers.getBuffer(CHINA_HAT_RENDER_TYPE);

            float hatScale = ClientModules.getChinaHatSize() / 100.0F;
            final float brimRadius = 1.18F * hatScale;
            final float brimY = 0.015F;
            final float peakY = 0.51F * hatScale;

            // Keep the hat translucent. A separate dark tint is drawn over the head
            // first, so the skin does not visually overpower the cone surface.
            final int peakColor = 0x985FE0A5;
            final int edgeColor = 0x9413A876;
            final int rimColor = 0xA014805F;

            // One continuous cone surface. Each quad is a triangle (last vertex
            // repeats the peak) so the outline stays perfectly circular and smooth.
            for (int i = 0; i < SEGMENTS; i++) {
                float a0 = angle(i);
                float a1 = angle(i + 1);
                float x0 = (float)Math.cos(a0);
                float z0 = (float)Math.sin(a0);
                float x1 = (float)Math.cos(a1);
                float z1 = (float)Math.sin(a1);

                float t0 = i / (float)SEGMENTS;
                float t1 = (i + 1) / (float)SEGMENTS;
                int c0 = blend(peakColor, edgeColor, t0);
                int c1 = blend(peakColor, edgeColor, t1);

                addQuad(hat, matrix,
                        0.0F, peakY, 0.0F, peakColor,
                        x0 * brimRadius, brimY, z0 * brimRadius, c0,
                        x1 * brimRadius, brimY, z1 * brimRadius, c1,
                        0.0F, peakY, 0.0F, peakColor);
            }

            // Fine, dark-green rolled edge: only a narrow rim, not a second flat disk.
            final float rimInnerRadius = brimRadius - 0.035F * hatScale;
            final float rimBottomY = brimY - 0.028F * hatScale;
            for (int i = 0; i < SEGMENTS; i++) {
                float a0 = angle(i);
                float a1 = angle(i + 1);
                float x0 = (float)Math.cos(a0);
                float z0 = (float)Math.sin(a0);
                float x1 = (float)Math.cos(a1);
                float z1 = (float)Math.sin(a1);

                addQuad(hat, matrix,
                        x0 * rimInnerRadius, brimY, z0 * rimInnerRadius, rimColor,
                        x0 * brimRadius, brimY, z0 * brimRadius, rimColor,
                        x1 * brimRadius, rimBottomY, z1 * brimRadius, rimColor,
                        x1 * rimInnerRadius, rimBottomY, z1 * rimInnerRadius, rimColor);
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
