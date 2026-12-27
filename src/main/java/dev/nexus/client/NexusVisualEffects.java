package dev.nexus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class NexusVisualEffects {
    private static final int SEGMENTS = 48;
    private static final int HARD_MAX_PARTICLES = 800;
    private static final Random RANDOM = new Random();

    // Keep particles and animated visual effects in their own batch so they cannot
    // interfere with the translucent China Hat render queue.
    private static final RenderType EFFECT_RENDER_TYPE = NexusWorldRender.getVisualEffectsRenderType();
    // Dedicated overlay pipeline keeps the target outline visible through terrain.
    private static final RenderType TARGET_ESP_RENDER_TYPE = NexusWorldRender.getTargetEspRenderType();

    private static final List<EffectParticle> PARTICLES = new ArrayList<>();
    private static final List<JumpRing> JUMP_RINGS = new ArrayList<>();
    private static final List<KillRing> KILL_RINGS = new ArrayList<>();
    private static final Map<Integer, PendingKill> PENDING_KILLS = new HashMap<>();
    private static boolean previousGrounded = true;
    private static long lastWorldSpawnTick = -1L;

    private NexusVisualEffects() {}

    public static void register() {
        // Render after the main world pass so target overlays and particles remain visible.
        WorldRenderEvents.END_MAIN.register(NexusVisualEffects::render);
    }

    public static void tick(Minecraft client) {
        if (client.player == null || client.level == null) {
            previousGrounded = true;
            PARTICLES.clear();
            JUMP_RINGS.clear();
            KILL_RINGS.clear();
            PENDING_KILLS.clear();
            return;
        }

        LocalPlayer player = client.player;
        long now = System.nanoTime();
        long tick = client.level.getGameTime();

        if (!ClientModules.isEnabled("KillEffect")) {
            PENDING_KILLS.clear();
        } else {
            for (Iterator<Map.Entry<Integer, PendingKill>> it = PENDING_KILLS.entrySet().iterator(); it.hasNext();) {
                PendingKill pending = it.next().getValue();
                Entity target = pending.target;
                if (now - pending.startedAt > 4_000_000_000L) {
                    it.remove();
                } else if ((target instanceof LivingEntity living && living.isDeadOrDying()) || target.isRemoved()) {
                    Vec3 playerPos = player.position();
                    if (playerPos.distanceToSqr(pending.position) <= 64.0 * 64.0) {
                        spawnKillEffect(pending.position, ClientModules.getKillEffectStyle());
                    }
                    it.remove();
                }
            }
        }

        if (ClientModules.isEnabled("JumpCircles")) {
            boolean grounded = player.onGround();
            if (previousGrounded && !grounded && player.getDeltaMovement().y > 0.08) {
                if (JUMP_RINGS.size() >= 10) JUMP_RINGS.remove(0);
                JUMP_RINGS.add(new JumpRing(player.getX(), player.getY() + 0.025,
                        player.getZ(), now));
            }
            previousGrounded = grounded;
        } else {
            previousGrounded = player.onGround();
        }

        if (ClientModules.isEnabled("WorldParticles")
                && tick != lastWorldSpawnTick && tick % 3L == 0L) {
            lastWorldSpawnTick = tick;
            int ambientLimit = Math.min(600, Math.max(24, ClientModules.getParticleLimit() * 3 / 4));
            int spawnPerPulse = Math.max(2, Math.min(8, ClientModules.getParticleLimit() / 100));
            for (int i = 0; i < spawnPerPulse && countAmbient() < ambientLimit; i++) {
                double x = player.getX() + (RANDOM.nextDouble() - 0.5) * 14.0;
                double y = player.getY() + 0.8 + RANDOM.nextDouble() * 4.5;
                double z = player.getZ() + (RANDOM.nextDouble() - 0.5) * 14.0;
                addParticle(x, y, z,
                        (RANDOM.nextDouble() - 0.5) * 0.006,
                        0.003 + RANDOM.nextDouble() * 0.008,
                        (RANDOM.nextDouble() - 0.5) * 0.006,
                        0.035F + RANDOM.nextFloat() * 0.025F,
                        ClientModules.getThemeStartColor(), false, true, 2_400_000_000L);
            }
        }

        for (Iterator<EffectParticle> it = PARTICLES.iterator(); it.hasNext();) {
            EffectParticle p = it.next();
            if (now - p.startedAt >= p.lifeNanos) {
                it.remove();
                continue;
            }
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            p.vy *= p.bubble ? 0.992 : 0.975;
            if (!p.bubble) p.vy -= 0.0007;
        }

        for (Iterator<JumpRing> it = JUMP_RINGS.iterator(); it.hasNext();) {
            if (now - it.next().startedAt > 720_000_000L) it.remove();
        }
        for (Iterator<KillRing> it = KILL_RINGS.iterator(); it.hasNext();) {
            if (now - it.next().startedAt > 1_050_000_000L) it.remove();
        }
    }

    public static void onHit(Entity target) {
        if (target == null || target.isRemoved()) return;
        if (ClientModules.isEnabled("KillEffect") && target instanceof Player
                && target != Minecraft.getInstance().player) {
            PENDING_KILLS.put(target.getId(), new PendingKill(target, target.position(), System.nanoTime()));
        }
        Vec3 pos = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);

        if (ClientModules.isEnabled("HitBubble")) {
            int bubbleCount = Math.max(5, Math.min(24, ClientModules.getParticleLimit() / 48));
            for (int i = 0; i < bubbleCount; i++) {
                double a = Math.PI * 2.0 * i / 5.0;
                addParticle(pos.x + Math.cos(a) * 0.18,
                        pos.y + RANDOM.nextDouble() * 0.26,
                        pos.z + Math.sin(a) * 0.18,
                        Math.cos(a) * 0.0025, 0.012 + RANDOM.nextDouble() * 0.006,
                        Math.sin(a) * 0.0025,
                        0.10F + RANDOM.nextFloat() * 0.045F,
                        ClientModules.getThemeStartColor(), true, false, 900_000_000L);
            }
        }

        if (ClientModules.isEnabled("HitParticles")) {
            int hitCount = Math.max(12, Math.min(48, ClientModules.getParticleLimit() / 18));
            for (int i = 0; i < hitCount; i++) {
                double a = RANDOM.nextDouble() * Math.PI * 2.0;
                double speed = 0.015 + RANDOM.nextDouble() * 0.027;
                addParticle(pos.x, pos.y, pos.z,
                        Math.cos(a) * speed,
                        0.012 + RANDOM.nextDouble() * 0.023,
                        Math.sin(a) * speed,
                        0.035F + RANDOM.nextFloat() * 0.035F,
                        (i & 1) == 0 ? ClientModules.getThemeStartColor()
                                : ClientModules.getThemeEndColor(),
                        false, false, 650_000_000L);
            }
        }
    }

    private static void spawnKillEffect(Vec3 pos, int style) {
        long now = System.nanoTime();
        if (KILL_RINGS.size() >= 16) KILL_RINGS.remove(0);
        KILL_RINGS.add(new KillRing(pos.x, pos.y + 0.035, pos.z, now, style));
        int count = style == 3 ? 48 : 32;
        for (int i = 0; i < count; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double speed = style == 1 ? 0.006 + RANDOM.nextDouble() * 0.008
                    : 0.018 + RANDOM.nextDouble() * 0.035;
            double vx = Math.cos(angle) * speed;
            double vz = Math.sin(angle) * speed;
            double vy = style == 1 ? 0.018 + RANDOM.nextDouble() * 0.012
                    : 0.012 + RANDOM.nextDouble() * 0.034;
            if (style == 1) {
                double spiral = i * 0.48;
                double radius = 0.18 + (i / (double)count) * 0.55;
                vx = Math.cos(spiral) * radius * 0.012;
                vz = Math.sin(spiral) * radius * 0.012;
                vy = 0.014 + RANDOM.nextDouble() * 0.012;
            }
            int color = (i & 1) == 0 ? ClientModules.getThemeStartColor() : ClientModules.getThemeEndColor();
            addParticle(pos.x, pos.y + 0.35, pos.z, vx, vy, vz,
                    0.045F + RANDOM.nextFloat() * 0.045F, color, false, false,
                    style == 1 ? 1_450_000_000L : 900_000_000L);
        }
    }

    private static int countAmbient() {
        int count = 0;
        for (EffectParticle p : PARTICLES) if (p.ambient) count++;
        return count;
    }

    private static void addParticle(double x, double y, double z,
                                    double vx, double vy, double vz,
                                    float size, int color, boolean bubble,
                                    boolean ambient, long life) {
        int particleLimit = Math.min(HARD_MAX_PARTICLES, Math.max(80, ClientModules.getParticleLimit()));
        if (PARTICLES.size() >= particleLimit) {
            int remove = -1;
            for (int i = 0; i < PARTICLES.size(); i++) {
                if (PARTICLES.get(i).ambient) { remove = i; break; }
            }
            PARTICLES.remove(remove >= 0 ? remove : 0);
        }
        PARTICLES.add(new EffectParticle(x, y, z, vx, vy, vz, size, color,
                bubble, ambient, System.nanoTime(), life));
    }

    private static final class EffectParticle {
        double x, y, z, vx, vy, vz;
        final float size;
        final int color;
        final boolean bubble, ambient;
        final long startedAt, lifeNanos;

        EffectParticle(double x, double y, double z, double vx, double vy, double vz,
                       float size, int color, boolean bubble, boolean ambient,
                       long startedAt, long lifeNanos) {
            this.x=x; this.y=y; this.z=z;
            this.vx=vx; this.vy=vy; this.vz=vz;
            this.size=size; this.color=color; this.bubble=bubble; this.ambient=ambient;
            this.startedAt=startedAt; this.lifeNanos=lifeNanos;
        }
    }

    private static final class PendingKill {
        final Entity target;
        final Vec3 position;
        final long startedAt;
        PendingKill(Entity target, Vec3 position, long startedAt) {
            this.target = target;
            this.position = position;
            this.startedAt = startedAt;
        }
    }

    private static final class KillRing {
        final double x, y, z;
        final long startedAt;
        final int style;
        KillRing(double x, double y, double z, long startedAt, int style) {
            this.x=x; this.y=y; this.z=z; this.startedAt=startedAt; this.style=style;
        }
    }

    private static final class JumpRing {
        final double x, y, z;
        final long startedAt;
        JumpRing(double x, double y, double z, long startedAt) {
            this.x=x; this.y=y; this.z=z; this.startedAt=startedAt;
        }
    }

    private static void render(WorldRenderContext context) {
        boolean any = ClientModules.isEnabled("TargetESP")
                || ClientModules.isEnabled("JumpCircles") && !JUMP_RINGS.isEmpty()
                || !KILL_RINGS.isEmpty() || !PARTICLES.isEmpty();
        if (!any) return;

        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;

        var consumers = context.consumers();
        PoseStack matrices = context.matrices();
        if (consumers == null || matrices == null) return;

        Camera camera = context.gameRenderer().getMainCamera();
        Vec3 cam = camera.position();
        // Finish the main visual-effects batch before switching to TargetESP's
        // separate depth-independent buffer. Switching flushes the current builder.
        VertexConsumer buffer = consumers.getBuffer(EFFECT_RENDER_TYPE);

        boolean targetEspEnabled = ClientModules.isEnabled("TargetESP");
        if (targetEspEnabled) renderTarget(client, camera, matrices, buffer, cam);
        if (ClientModules.isEnabled("JumpCircles")) renderJumpRings(matrices, buffer, cam);
        if (!KILL_RINGS.isEmpty()) renderKillRings(matrices, buffer, cam);
        if (!PARTICLES.isEmpty()) renderParticles(matrices, buffer, camera, cam);

        // This MUST be the last buffer requested in this callback: getBuffer() may
        // flush and close the previous builder, so never reuse 'buffer' afterwards.
        if (targetEspEnabled && client.hitResult instanceof EntityHitResult hit) {
            Entity target = hit.getEntity();
            if (target != null && !target.isRemoved() && target != client.player) {
                VertexConsumer outlineBuffer = consumers.getBuffer(TARGET_ESP_RENDER_TYPE);
                float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                Vec3 position = target.getPosition(partial);
                Vec3 relative = position.subtract(cam);
                AABB worldBox = target.getBoundingBox();
                // Keep the outline just outside the rendered entity model. The slight
                // expansion avoids z-fighting and prevents the frame from tinting skin.
                AABB localBox = new AABB(
                        worldBox.minX - target.getX() - 0.065, worldBox.minY - target.getY() - 0.04,
                        worldBox.minZ - target.getZ() - 0.065, worldBox.maxX - target.getX() + 0.065,
                        worldBox.maxY - target.getY() + 0.04, worldBox.maxZ - target.getZ() + 0.065
                );
                matrices.pushPose();
                try {
                    matrices.translate(relative.x, relative.y, relative.z);
                    drawTargetOutline(outlineBuffer, matrices.last().pose(),
                            localBox, ClientModules.getThemeEndColor());
                } finally {
                    matrices.popPose();
                }
            }
        }
    }

    private static void renderTarget(Minecraft client, Camera camera, PoseStack matrices,
                                     VertexConsumer buffer, Vec3 cam) {
        // Only the entity selected by Minecraft's normal crosshair hit test is shown.
        if (!(client.hitResult instanceof EntityHitResult hit)) return;
        Entity target = hit.getEntity();
        if (target == null || target.isRemoved() || target == client.player) return;

        float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 p = target.getPosition(partial);
        float w = Math.max(0.52F, target.getBbWidth() * 0.82F);
        float h = Math.max(1.0F, target.getBbHeight());
        float phase = (System.nanoTime() % 6_000_000_000L) / 6_000_000_000.0F
                * (float)(Math.PI * 2.0);
        int a = withAlpha(ClientModules.getThemeStartColor(), 205);
        int b = withAlpha(ClientModules.getThemeEndColor(), 190);

        matrices.pushPose();
        try {
            matrices.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            Matrix4f m = matrices.last().pose();
            float radius = w * 0.78F;
            switch (ClientModules.getTargetEspMode()) {
                case 0 -> { // GHOSTS
                    for (int i = 0; i < 3; i++) {
                        float angle = phase + i * (float)(Math.PI * 2.0 / 3.0);
                        float y = h * (0.25F + i * 0.22F)
                                + (float)Math.sin(phase * 1.5F + i) * 0.10F;
                        drawOrb(buffer, m, (float)Math.cos(angle) * radius, y,
                                (float)Math.sin(angle) * radius, 0.12F, i % 2 == 0 ? a : b);
                    }
                }
                case 1 -> drawRing(buffer, m, radius, 0.06F, 0.035F, a, phase);
                case 2 -> drawSquare(buffer, m, radius, h, a);
                case 3 -> {
                    drawRingTilted(buffer, m, radius, h * 0.5F, 0.045F, 0.45F, a, phase);
                    drawRingTilted(buffer, m, radius * 0.82F, h * 0.5F,
                            0.035F, -0.5F, b, -phase * 1.2F);
                    for (int i = 0; i < 4; i++) {
                        float angle = phase * 1.2F + i * (float)Math.PI / 2.0F;
                        drawOrb(buffer, m, (float)Math.cos(angle) * radius,
                                h * 0.5F + (float)Math.sin(angle) * 0.2F,
                                (float)Math.sin(angle) * radius, 0.07F, b);
                    }
                }
                case 4 -> {
                    for (int i = 0; i < 4; i++) {
                        drawRing(buffer, m, radius * (1.0F + (i % 2) * 0.08F),
                                h * (0.12F + i * 0.22F), 0.025F,
                                i % 2 == 0 ? a : b, phase + i * 0.4F);
                    }
                }
                case 5 -> drawRibbons(buffer, m, radius, h, phase, a, b);
                case 6 -> {
                    float scan = 0.5F + 0.5F * (float)Math.sin(phase * 1.4F);
                    float y = 0.08F + scan * Math.max(0.15F, h - 0.16F);
                    drawRing(buffer, m, radius * 1.08F, y, 0.045F, a, phase);
                    drawRing(buffer, m, radius * 0.78F, y + 0.012F, 0.018F, b, -phase);
                }
                default -> drawRing(buffer, m, radius, 0.06F, 0.035F, a, phase);
            }
        } finally {
            matrices.popPose();
        }
    }

    private static void drawTargetOutline(VertexConsumer buffer, Matrix4f matrix,
                                          AABB box, int color) {
        float x0 = (float)box.minX, y0 = (float)box.minY, z0 = (float)box.minZ;
        float x1 = (float)box.maxX, y1 = (float)box.maxY, z1 = (float)box.maxZ;
        drawTargetEdge(buffer, matrix, x0, y0, z0, x1, y0, z0, color);
        drawTargetEdge(buffer, matrix, x1, y0, z0, x1, y0, z1, color);
        drawTargetEdge(buffer, matrix, x1, y0, z1, x0, y0, z1, color);
        drawTargetEdge(buffer, matrix, x0, y0, z1, x0, y0, z0, color);
        drawTargetEdge(buffer, matrix, x0, y1, z0, x1, y1, z0, color);
        drawTargetEdge(buffer, matrix, x1, y1, z0, x1, y1, z1, color);
        drawTargetEdge(buffer, matrix, x1, y1, z1, x0, y1, z1, color);
        drawTargetEdge(buffer, matrix, x0, y1, z1, x0, y1, z0, color);
        drawTargetEdge(buffer, matrix, x0, y0, z0, x0, y1, z0, color);
        drawTargetEdge(buffer, matrix, x1, y0, z0, x1, y1, z0, color);
        drawTargetEdge(buffer, matrix, x1, y0, z1, x1, y1, z1, color);
        drawTargetEdge(buffer, matrix, x0, y0, z1, x0, y1, z1, color);
    }

    private static void drawTargetEdge(VertexConsumer buffer, Matrix4f matrix,
                                       float x0, float y0, float z0,
                                       float x1, float y1, float z1, int color) {
        float dx = x1 - x0, dz = z1 - z0;
        float length = (float)Math.sqrt(dx * dx + dz * dz);
        float halfWidth = 0.018F;
        float px = length < 0.0001F ? halfWidth : -dz / length * halfWidth;
        float pz = length < 0.0001F ? 0.0F : dx / length * halfWidth;
        addQuad(buffer, matrix,
                x0 + px, y0, z0 + pz, color,
                x0 - px, y0, z0 - pz, color,
                x1 - px, y1, z1 - pz, color,
                x1 + px, y1, z1 + pz, color);
    }

    private static void renderJumpRings(PoseStack matrices, VertexConsumer buffer, Vec3 cam) {
        long now = System.nanoTime();
        for (JumpRing ring : JUMP_RINGS) {
            float t = Math.min(1.0F, (now - ring.startedAt) / 720_000_000.0F);
            float progress = 1.0F - (1.0F - t) * (1.0F - t);
            float radius = 0.16F + progress * 1.15F;
            int color = withAlpha(ClientModules.getThemeEndColor(), (int)(190.0F * (1.0F - t)));
            matrices.pushPose();
            try {
                matrices.translate(ring.x - cam.x, ring.y - cam.y, ring.z - cam.z);
                drawRing(buffer, matrices.last().pose(), radius, 0.0F,
                        0.032F * (1.0F - t * 0.45F), color, 0.0F);
            } finally {
                matrices.popPose();
            }
        }
    }

    private static void renderKillRings(PoseStack matrices, VertexConsumer buffer, Vec3 cam) {
        long now = System.nanoTime();
        for (KillRing ring : KILL_RINGS) {
            float t = Math.min(1.0F, (now - ring.startedAt) / 1_050_000_000.0F);
            float fade = 1.0F - t;
            float radius = 0.12F + t * (ring.style == 0 ? 1.95F : 1.35F);
            int color = withAlpha(ClientModules.getThemeEndColor(), (int)(210.0F * fade));
            matrices.pushPose();
            try {
                matrices.translate(ring.x - cam.x, ring.y - cam.y, ring.z - cam.z);
                Matrix4f m = matrices.last().pose();
                if (ring.style != 1) {
                    drawRing(buffer, m, radius, 0.0F, 0.045F * fade + 0.008F,
                            color, t * 1.8F);
                }
                if (ring.style == 3) {
                    drawRing(buffer, m, radius * 0.72F, 0.10F, 0.025F * fade + 0.006F,
                            withAlpha(ClientModules.getThemeStartColor(), (int)(185.0F * fade)), -t * 2.4F);
                }
            } finally {
                matrices.popPose();
            }
        }
    }

    private static void renderParticles(PoseStack matrices, VertexConsumer buffer,
                                        Camera camera, Vec3 cam) {
        long now = System.nanoTime();
        for (EffectParticle p : PARTICLES) {
            float t = Math.max(0.0F, Math.min(1.0F,
                    (now - p.startedAt) / (float)p.lifeNanos));
            float fade = 1.0F - t;
            int color = withAlpha(p.color, (int)(((p.color >>> 24) & 255) * fade));
            float size = p.size * (p.bubble ? (0.85F + t * 0.3F) : fade);
            if (size <= 0.002F) continue;

            matrices.pushPose();
            try {
                matrices.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
                matrices.mulPose(camera.rotation());
                Matrix4f m = matrices.last().pose();
                if (p.bubble) {
                    drawRing(buffer, m, size, 0.0F, Math.max(0.008F, size * 0.14F), color, t * 1.6F);
                    addQuad(buffer, m,
                            -size * 0.25F, size * 0.18F, 0.0F, withAlpha(0xFFFFFFFF, (int)(80 * fade)),
                            -size * 0.06F, size * 0.32F, 0.0F, withAlpha(0xFFFFFFFF, (int)(55 * fade)),
                            size * 0.04F, size * 0.10F, 0.0F, withAlpha(0xFFFFFFFF, (int)(20 * fade)),
                            -size * 0.14F, size * 0.08F, 0.0F, withAlpha(0xFFFFFFFF, (int)(20 * fade)));
                } else {
                    drawDiamond(buffer, m, size, color);
                }
            } finally {
                matrices.popPose();
            }
        }
    }

    private static void drawRing(VertexConsumer buffer, Matrix4f m, float radius,
                                 float y, float thickness, int color, float rotation) {
        float inner = Math.max(0.01F, radius - thickness);
        for (int i = 0; i < SEGMENTS; i++) {
            float a0 = rotation + angle(i), a1 = rotation + angle(i + 1);
            float x0 = (float)Math.cos(a0), z0 = (float)Math.sin(a0);
            float x1 = (float)Math.cos(a1), z1 = (float)Math.sin(a1);
            addQuad(buffer,m,
                    x0*inner,y,z0*inner,color,
                    x0*radius,y,z0*radius,color,
                    x1*radius,y,z1*radius,color,
                    x1*inner,y,z1*inner,color);
        }
    }

    private static void drawRingTilted(VertexConsumer buffer, Matrix4f m,
                                       float radius, float y, float thickness,
                                       float tilt, int color, float phase) {
        for (int i=0;i<SEGMENTS;i++) {
            float a0=phase+angle(i),a1=phase+angle(i+1);
            float x0=(float)Math.cos(a0),z0=(float)Math.sin(a0);
            float x1=(float)Math.cos(a1),z1=(float)Math.sin(a1);
            float y0=y+(float)Math.sin(a0)*tilt,y1=y+(float)Math.sin(a1)*tilt;
            float inner=radius-thickness;
            addQuad(buffer,m,
                    x0*inner,y0,z0*inner,color,
                    x0*radius,y0,z0*radius,color,
                    x1*radius,y1,z1*radius,color,
                    x1*inner,y1,z1*inner,color);
        }
    }

    private static void drawSquare(VertexConsumer buffer, Matrix4f m,
                                    float radius, float height, int color) {
        float x0=-radius,x1=radius,z0=-radius,z1=radius;
        segment(buffer,m,x0,.04F,z0,x1,.04F,z0,.025F,color);
        segment(buffer,m,x1,.04F,z0,x1,.04F,z1,.025F,color);
        segment(buffer,m,x1,.04F,z1,x0,.04F,z1,.025F,color);
        segment(buffer,m,x0,.04F,z1,x0,.04F,z0,.025F,color);
        segment(buffer,m,x0,height,z0,x1,height,z0,.025F,color);
        segment(buffer,m,x1,height,z0,x1,height,z1,.025F,color);
        segment(buffer,m,x1,height,z1,x0,height,z1,.025F,color);
        segment(buffer,m,x0,height,z1,x0,height,z0,.025F,color);
        segment(buffer,m,x0,.04F,z0,x0,height,z0,.025F,color);
        segment(buffer,m,x1,.04F,z0,x1,height,z0,.025F,color);
        segment(buffer,m,x1,.04F,z1,x1,height,z1,.025F,color);
        segment(buffer,m,x0,.04F,z1,x0,height,z1,.025F,color);
    }

    private static void drawRibbons(VertexConsumer buffer, Matrix4f m,
                                    float radius, float height, float phase, int a, int b) {
        int steps=48;
        for(int ribbon=0;ribbon<2;ribbon++) for(int i=0;i<steps;i++) {
            float t0=i/(float)steps,t1=(i+1)/(float)steps;
            float p0=phase+t0*(float)Math.PI*5.0F+ribbon*(float)Math.PI;
            float p1=phase+t1*(float)Math.PI*5.0F+ribbon*(float)Math.PI;
            float r0=radius*(.78F+.08F*(float)Math.sin(t0*Math.PI*4.0));
            float r1=radius*(.78F+.08F*(float)Math.sin(t1*Math.PI*4.0));
            float y0=.08F+t0*(height-.16F),y1=.08F+t1*(height-.16F);
            float x0=(float)Math.cos(p0),z0=(float)Math.sin(p0);
            float x1=(float)Math.cos(p1),z1=(float)Math.sin(p1);
            int c0=blend(a,b,t0),c1=blend(a,b,t1);
            addQuad(buffer,m,
                    x0*(r0-.03F),y0,z0*(r0-.03F),c0,
                    x0*(r0+.03F),y0,z0*(r0+.03F),c0,
                    x1*(r1+.03F),y1,z1*(r1+.03F),c1,
                    x1*(r1-.03F),y1,z1*(r1-.03F),c1);
        }
    }

    private static void drawOrb(VertexConsumer buffer, Matrix4f m,
                                float x, float y, float z, float size, int color) {
        drawRingTilted(buffer,m,size,y,size*.12F,.28F,color,0.0F);
        float s=size*.42F;
        addQuad(buffer,m,x,y+s,z,color,x+s,y,z,color,x,y-s,z,color,x-s,y,z,color);
    }

    private static void segment(VertexConsumer buffer, Matrix4f m,
                                float x0,float y0,float z0,float x1,float y1,float z1,
                                float width,int color) {
        float dx=x1-x0,dz=z1-z0,len=(float)Math.sqrt(dx*dx+dz*dz);
        float px,pz;
        if(len<.0001F){px=width;pz=0;}else{px=-dz/len*width;pz=dx/len*width;}
        addQuad(buffer,m,
                x0+px,y0,z0+pz,color,x0-px,y0,z0-pz,color,
                x1-px,y1,z1-pz,color,x1+px,y1,z1+pz,color);
    }

    private static void drawDiamond(VertexConsumer buffer, Matrix4f m,float size,int color) {
        addQuad(buffer,m,0,size,0,color,size*.65F,0,0,color,
                0,-size,0,color,-size*.65F,0,0,color);
    }

    private static int withAlpha(int color,int alpha) {
        return (Math.max(0,Math.min(255,alpha))<<24)|(color&0x00FFFFFF);
    }
    private static float angle(int i) { return (float)(Math.PI*2.0*i/SEGMENTS); }
    private static void addQuad(VertexConsumer c,Matrix4f m,
                                float x0,float y0,float z0,int c0,
                                float x1,float y1,float z1,int c1,
                                float x2,float y2,float z2,int c2,
                                float x3,float y3,float z3,int c3) {
        c.addVertex(m,x0,y0,z0).setColor(c0);
        c.addVertex(m,x1,y1,z1).setColor(c1);
        c.addVertex(m,x2,y2,z2).setColor(c2);
        c.addVertex(m,x3,y3,z3).setColor(c3);
    }

    private static int blend(int first, int second, float amount) {
        float t = Math.max(0.0F, Math.min(1.0F, amount));
        int a1 = (first >>> 24) & 255;
        int r1 = (first >>> 16) & 255;
        int g1 = (first >>> 8) & 255;
        int b1 = first & 255;
        int a2 = (second >>> 24) & 255;
        int r2 = (second >>> 16) & 255;
        int g2 = (second >>> 8) & 255;
        int b2 = second & 255;
        int a = Math.round(a1 + (a2 - a1) * t);
        int r = Math.round(r1 + (r2 - r1) * t);
        int g = Math.round(g1 + (g2 - g1) * t);
        int b = Math.round(b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
