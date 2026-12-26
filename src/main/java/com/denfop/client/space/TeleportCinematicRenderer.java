package com.denfop.client.space;

import com.denfop.items.space.teleport.SpaceTeleportFxType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import org.joml.Matrix4f;
import net.minecraft.client.renderer.GameRenderer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import java.util.Locale;
import java.util.Random;

public final class TeleportCinematicRenderer {
    private static VertexBuffer tunnel;
    private static TeleportRenderSettings.Quality meshQuality;
    private static boolean meshFailed;
    private static final float TAU = (float)(Math.PI * 2);
    private static final float[][] STARS = new float[2048][4];
    static {
        Random random = new Random(0x49555450L);
        for (float[] s : STARS)
            for (int i = 0; i < s.length; i++)
                s[i] = random.nextFloat();
    }

    private TeleportCinematicRenderer() {}

    public static void close() {
        if (tunnel != null) {
            tunnel.close();
            tunnel = null;
        }
        meshQuality = null;
        meshFailed = false;
    }

    public static float[] palette(SpaceTeleportClientState s) {
        if (s.timeline().emergency())
            return new float[]{1f, .38f, .09f};
        if (s.isFxReverse())
            return new float[]{1f, .32f, .49f};
        if (TeleportAnimationTimeline.arrival(s.getFxType())) {
            String name = s.getFxBodyName().toLowerCase(Locale.ROOT);
            if (name.contains("mars"))
                return new float[]{1f, .48f, .24f};
            if (name.contains("venus"))
                return new float[]{1f, .78f, .26f};
            if (name.contains("moon"))
                return new float[]{.77f, .87f, 1f};
            if (name.contains("mercur"))
                return new float[]{1f, .85f, .62f};
        }
        return new float[]{.28f, .76f, 1f};
    }

    public static void render(Matrix4f matrix, int w, int h, SpaceTeleportClientState s) {
        TeleportRenderSettings.load();
        TeleportClientEvents.markRendering();
        if (w <= 0 || h <= 0)
            return;
        var q = TeleportRenderSettings.quality;
        float p = s.getFxProgress(), t = s.timeline().seconds(TeleportAnimationTimeline.now());
        float[] c = palette(s);
        boolean transit = TeleportAnimationTimeline.tunnel(s.getFxType());
        float intensity = s.timeline().intensity(TeleportAnimationTimeline.now());
        float motion = TeleportRenderSettings.motion ? 1f : .15f;
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST),
                blend = GL11.glIsEnabled(GL11.GL_BLEND), cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int sr = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dr = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB),
                sa = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA),
                da = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        float[] oldColor = RenderSystem.getShaderColor().clone();
        var oldShader = RenderSystem.getShader();
        try {
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);

            BufferBuilder bg = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            float blackout = transit ? 1f : TeleportAnimationTimeline.arrival(s.getFxType()) ? 1 - TeleportAnimationTimeline
                    .smooth(p * 1.65f) : .25f * intensity + .75f * TeleportAnimationTimeline.smooth((p - .65f) / .35f);
            quad(bg, matrix, 0, 0, w, h, .015f, .023f, .065f, blackout);
            BufferUploader.drawWithShader(bg.buildOrThrow());
            if (transit && !meshFailed) {
                try {
                    drawTunnel(w, h, t * motion, c, q, s.isFxReverse());
                }
                catch (RuntimeException e) {
                    close();
                    meshFailed = true;
                    com.mojang.logging.LogUtils.getLogger().warn("[IU/Teleport] Tunnel VBO failed; using batched fallback",
                            e);
                }
            }
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            float cx = w * .5f, cy = h * .5f, base = Math.min(w, h);
            float a = transit ? 1f : intensity;
            float phase = t * motion;
            if (!transit || meshFailed) {
                float core = base * (transit ? .08f : .018f + .09f * a);
                disc(b, matrix, cx, cy, core * 3.5f, c, .19f * a);
                disc(b, matrix, cx, cy, core * .9f, c, .65f * a);
                disc(b, matrix, cx, cy, core * .42f, new float[]{.9f, .96f, 1}, .72f * a);
                for (int i = 0; i < q.spirals + 2; i++) {
                    float r = base * (.08f + i * .055f + (transit ? 0 : TeleportAnimationTimeline.arrival(s.getFxType())
                            ? p * .55f : (1 - p) * .09f));
                    ring(b, matrix, cx, cy, r, Math.max(1, base * .006f), phase * (i % 2 == 0 ? 1 : -1) + i,
                            q.segments, c, .32f * a);
                }
            }
            for (int i = 0; i < (transit && !meshFailed ? Math.max(16, q.particles / 4) : q.particles); i++) {
                float[] star = STARS[i];
                float angle = star[0] * TAU + phase * (.14f + star[1] * .35f) * (s.isFxReverse() ? -1 : 1);
                float travel = fract(star[2] + phase * (.17f + star[3] * .32f));
                if (TeleportAnimationTimeline.charge(s.getFxType()))
                    travel = 1 - travel;
                float radius = (.02f + travel * travel * .85f) * Math.max(w, h);
                float dx = (float) Math.cos(angle), dy = (float) Math.sin(angle);
                float x = cx + dx * radius, y = cy + dy * radius;
                float len = (2 + travel * travel * (transit ? 60 : 22)) * motion;
                float width = .5f + star[1] * 1.3f;
                float alpha = (.14f + .48f * star[3]) * a * (.35f + .65f * travel);
                v(b, matrix, x - dy * width, y + dx * width, 0, c, alpha);
                v(b, matrix, x + dy * width, y - dx * width, 0, c, alpha);
                v(b, matrix, x - dx * len, y - dy * len, 0, c, 0);
            }

            if (TeleportAnimationTimeline.arrival(s.getFxType())) {
                ring(b, matrix, cx, cy, base * (.04f + p * .9f), base * .012f, 0, q.segments, c, .65f * (1
                        - p));
            }
            if (TeleportRenderSettings.flashes && !transit) {
                float flash = TeleportAnimationTimeline.charge(s.getFxType()) ? Math.max(0,(p - .9f) * 10)
                        : Math.max(0, 1 - p * 8);
                quad(b, matrix, 0, 0, w, h, c[0], c[1], c[2], flash * .2f);
            }
            BufferUploader.drawWithShader(b.buildOrThrow());
        } finally {
            BufferUploader.reset();
            RenderSystem.setShader(() -> oldShader);
            RenderSystem.setShaderColor(oldColor[0], oldColor[1], oldColor[2], oldColor[3]);
            RenderSystem.depthMask(depthWrite);
            if (depth)
                RenderSystem.enableDepthTest();
            else
                RenderSystem.disableDepthTest();
            if (cull)
                RenderSystem.enableCull();
            else
                RenderSystem.disableCull();
            com.mojang.blaze3d.platform.GlStateManager._blendFuncSeparate(sr, dr, sa, da);
            if (blend)
                RenderSystem.enableBlend();
            else
                RenderSystem.disableBlend();
        }
        TeleportPostProcessor.apply(s, c);
    }

    private static void drawTunnel(int w, int h, float t, float[] color, TeleportRenderSettings.Quality quality,
            boolean reverse) {
        if (tunnel == null || quality != meshQuality) {
            close();
            buildTunnel(quality);
        }
        float spin = t * .34f * (reverse ? -1 : 1);
        Matrix4f projection = new Matrix4f().perspective((float) Math.toRadians(75),(float) w / h, .05f, 95f);
        Matrix4f view = new Matrix4f().rotateZ(spin).translate(0, 0,(t * 7) % 62.4f);
        RenderSystem.setShaderColor(color[0], color[1], color[2], 1);
        BufferUploader.reset();
        tunnel.bind();
        try {
            tunnel.drawWithShader(view, projection, GameRenderer.getPositionColorShader());
            view.translate(0, 0, -62.4f);
            tunnel.drawWithShader(view, projection, GameRenderer.getPositionColorShader());
        } finally {
            BufferUploader.reset();
        }
    }

    private static void buildTunnel(TeleportRenderSettings.Quality q) {
        try (ByteBufferBuilder allocator = new ByteBufferBuilder(512 * 1024)) {
            BufferBuilder b = new BufferBuilder(allocator, VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            int seg = q.segments;
            float[] white = {1, 1, 1};

            for (int k = 0; k < 24; k++) {
                float z = -1 - k * 2.6f, r = 3.2f + .28f * (float) Math.sin(k * TAU / 24 * 3);
                for (int j = 0; j < seg; j++) {
                    float a = j * TAU / seg, beta = (j + 1) * TAU / seg;
                    float shade = .12f + .48f * (.5f + .5f * (float) Math.sin(j * TAU / seg * 5 + k * TAU / 24 * 3));
                    tubeQuad(b, a, beta, r, r + .065f, z, z - .22f, white, shade);
                }
            }
            for (int arm = 0; arm < q.spirals; arm++)
                for (int k = 0; k < seg * 3; k++) {
                    float a = k * TAU * 3 / (seg * 3) + arm * TAU / q.spirals,
                            an = (k + 1) * TAU * 3 / (seg * 3) + arm * TAU / q.spirals;
                    float z = -1 - k * 62.4f / (seg * 3), zn = -1 - (k + 1) * 62.4f / (seg * 3);
                    tubeQuad(b, a, an, 3.0f, 3.13f, z, zn, white, .48f);
                }

            for (int i = 0; i < q.particles; i++) {
                float[] star = STARS[i];
                float a = star[0] * TAU, r = 1.7f + star[1] * 2.3f,
                        z = -2 - star[2] * 61;
                float x = (float) Math.cos(a) * r, y = (float) Math.sin(a) * r;
                raw(b, x - .018f, y, z, white, .48f);
                raw(b, x + .018f, y, z, white, .48f);
                raw(b, x, y, z - 1.2f - star[3] * 2, white, 0);
            }
            VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            try {
                BufferUploader.reset();
                buffer.bind();
                buffer.upload(b.buildOrThrow());
                tunnel = buffer;
                meshQuality = q;
            } catch (RuntimeException e) {
                buffer.close();
                throw e;
            } finally {
                BufferUploader.reset();
            }
        }
    }

    private static void tubeQuad(BufferBuilder b, float a, float d, float r, float rr, float z, float zz, float[] c,
            float alpha) {
        float x = (float) Math.cos(a), y = (float) Math.sin(a),
                u = (float) Math.cos(d), v = (float) Math.sin(d);
        raw(b, x * r, y * r, z, c, alpha);
        raw(b, u * r, v * r, zz, c, alpha);
        raw(b, u * rr, v * rr, zz, c, .03f);
        raw(b, x * r, y * r, z, c, alpha);
        raw(b, u * rr, v * rr, zz, c, .03f);
        raw(b, x * rr, y * rr, z, c, .03f);
    }

    private static void ring(BufferBuilder b, Matrix4f m, float x, float y, float r, float width, float phase,
            int n, float[] c, float alpha) {
        for (int i = 0; i < n; i++) {
            float a = phase + i * TAU / n, d = phase + (i + .8f) * TAU / n;
            float x1 = (float) Math.cos(a), y1 = (float) Math.sin(a),
                    x2 = (float) Math.cos(d), y2 = (float) Math.sin(d);
            v(b, m, x + x1 * r, y + y1 * r, 0, c, alpha);
            v(b, m, x + x2 * r, y + y2 * r, 0, c, alpha);
            v(b, m, x + x2 * (r + width), y + y2 * (r + width), 0, c, 0);
            v(b, m, x + x1 * r, y + y1 * r, 0, c, alpha);
            v(b, m, x + x2 * (r + width), y + y2 * (r + width), 0, c, 0);
            v(b, m, x + x1 * (r + width), y + y1 * (r + width), 0, c, 0);
        }
    }

    private static void disc(BufferBuilder b, Matrix4f m, float x, float y, float r, float[] c, float a) {
        for (int i = 0; i < 40; i++) {
            float p = i * TAU / 40, q = (i + 1) * TAU / 40;
            v(b, m, x, y, 0, c, a);
            v(b, m, x + (float) Math.cos(p) * r, y + (float) Math.sin(p) * r, 0, c, 0);
            v(b, m, x + (float) Math.cos(q) * r, y + (float) Math.sin(q) * r, 0, c, 0);
        }
    }

    private static void quad(BufferBuilder b, Matrix4f m, float x, float y, float u, float z, float r, float g,
            float bl, float a) {
        float[] c = {r, g, bl};
        v(b, m, x, y, 0, c, a);
        v(b, m, u, y, 0, c, a);
        v(b, m, u, z, 0, c, a);
        v(b, m, x, y, 0, c, a);
        v(b, m, u, z, 0, c, a);
        v(b, m, x, z, 0, c, a);
    }

    private static float fract(float t) {
        return t - (float) Math.floor(t);
    }

    private static int color(float f) {
        return Math.max(0, Math.min(255,(int)(f * 255)));
    }

    private static void v(BufferBuilder b, Matrix4f m, float x, float y, float z, float[] c, float a) {
        b.addVertex(m, x, y, z).setColor(color(c[0]), color(c[1]), color(c[2]), color(a));
    }

    private static void raw(BufferBuilder b, float x, float y, float z, float[] c, float a) {
        b.addVertex(x, y, z).setColor(color(c[0]), color(c[1]), color(c[2]), color(a));
    }
}
