package dev.nexus.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public final class NexusVisualEffects {
    private static final int SEGMENTS = 48;
    private static final int MAX_PARTICLES = 84;
    private static final int MAX_AMBIENT_PARTICLES = 32;
    private static final Random RANDOM = new Random();

    private static final RenderPipeline EFFECT_PIPELINE =
            RenderPipelinesInvoker.nexus$register(
                    RenderPipeline.builder()
                            .withLocation(Identifier.fromNamespaceAndPath(
                                    NexusClient.MOD_ID, "pipeline/visual_effects"))
                            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                            .withVertexShader("core/position_color")
                            .withFragmentShader("core/position_color")
                            .withCull(false)
                            .withBlend(BlendFunction.TRANSLUCENT)
                            .withDepthWrite(false)
                            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                            .build()
            );

    private static final RenderType EFFECT_RENDER_TYPE =
            RenderTypeInvoker.nexus$create(
                    "nexus_visual_effects",
                    RenderSetup.builder(EFFECT_PIPELINE).sortOnUpload().createRenderSetup()
            );

    private static final List<EffectParticle> PARTICLES = new ArrayList<>();
    private static final List<JumpRing> JUMP_RINGS = new ArrayList<>();
    private static boolean previousGrounded = true;
    private static long lastWorldSpawnTick = -1L;

    private NexusVisualEffects() {}

    public static void register() {
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(NexusVisualEffects::render);
    }

    public static void tick(Minecraft client) {
        if (client.player == null || client.level == null) {
            previousGrounded = true;
            PARTICLES.clear();
            JUMP_RINGS.clear();
            return;
        }

        LocalPlayer player = client.player;
        long now = System.nanoTime();
        long tick = client.level.getGameTime();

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
                && tick != lastWorldSpawnTick && tick % 5L == 0L) {
            lastWorldSpawnTick = tick;
            for (int i = 0; i < 2 && countAmbient() < MAX_AMBIENT_PARTICLES; i++) {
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
    }

    public static void onHit(Entity target) {
        if (target == null || target.isRemoved()) return;
        Vec3 pos = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);

        if (ClientModules.isEnabled("HitBubble")) {
            for (int i = 0; i < 5; i++) {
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
            for (int i = 0; i < 12; i++) {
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

    private static int countAmbient() {
        int count = 0;
        for (EffectParticle p : PARTICLES) if (p.ambient) count++;
        return count;
    }

    private static void addParticle(double x, double y, double z,
                                    double vx, double vy, double vz,
                                    float size, int color, boolean bubble,
                                    boolean ambient, long life) {
        if (PARTICLES.size() >= MAX_PARTICLES) {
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
                || !PARTICLES.isEmpty();
        if (!any) return;

        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;

        var consumers = context.consumers();
        PoseStack matrices = context.matrices();
        if (consumers == null || matrices == null) return;

        Camera camera = context.gameRenderer().getMainCamera();
        Vec3 cam = camera.position();
        VertexConsumer buffer = consumers.getBuffer(EFFECT_RENDER_TYPE);

        if (ClientModules.isEnabled("TargetESP")) renderTarget(client, camera, matrices, buffer, cam);
        if (ClientModules.isEnabled("JumpCircles")) renderJumpRings(matrices, buffer, cam);
        if (!PARTICLES.isEmpty()) renderParticles(matrices, buffer, camera, cam);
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
