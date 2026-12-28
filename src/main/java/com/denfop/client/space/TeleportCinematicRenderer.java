package com.denfop.client.space;

import com.denfop.client.gui.GuiColorMesh;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public final class TeleportCinematicRenderer {
    private static final float TAU = (float) (Math.PI * 2);
    private static final float TUNNEL_LENGTH = 62.4f;
    private static final float[][] STARS = new float[2048][4];
    private static TeleportRenderSettings.Quality meshQuality;
    private static TunnelVertex[] tunnel;

    static {
        Random random = new Random(0x49555450L);
        for (float[] star : STARS) {
            for (int i = 0; i < star.length; i++) {
                star[i] = random.nextFloat();
            }
        }
    }

    private TeleportCinematicRenderer() {}

    private record TunnelVertex(float x, float y, float z, float alpha) {}

    public static float[] palette(SpaceTeleportClientState s) {
        if (s.timeline().emergency()) return new float[] {1f, .38f, .09f};
        if (s.isFxReverse()) return new float[] {1f, .32f, .49f};
        if (TeleportAnimationTimeline.arrival(s.getFxType())) {
            String name = s.getFxBodyName().toLowerCase(Locale.ROOT);
            if (name.contains("mars")) return new float[] {1f, .48f, .24f};
            if (name.contains("venus")) return new float[] {1f, .78f, .26f};
            if (name.contains("moon")) return new float[] {.77f, .87f, 1f};
            if (name.contains("mercur")) return new float[] {1f, .85f, .62f};
        }
        return new float[] {.28f, .76f, 1f};
    }

    public static void render(
            GuiGraphicsExtractor graphics, int w, int h, SpaceTeleportClientState s) {
        if (w <= 0 || h <= 0) return;
        TeleportRenderSettings.load();
        var q = TeleportRenderSettings.quality;
        var timeline = s.timeline();
        var type = s.getFxType();
        long now = TeleportAnimationTimeline.now();
        float p = timeline.progress(now);
        float t = timeline.seconds(now);
        float[] c = palette(s);
        boolean transit = TeleportAnimationTimeline.tunnel(type);
        float intensity = timeline.intensity(now);
        float motion = TeleportRenderSettings.motion ? 1f : .15f;
        float blackout =
                transit
                        ? 1f
                        : TeleportAnimationTimeline.arrival(type)
                                ? 1f - TeleportAnimationTimeline.smooth(p * 1.65f)
                                : .25f * intensity
                                        + .75f
                                                * TeleportAnimationTimeline.smooth(
                                                        (p - .65f) / .35f);
        graphics.fill(0, 0, w, h, argb(.015f, .023f, .065f, blackout));
        graphics.nextStratum();

        if (transit && meshQuality != q) {
            tunnel = buildTunnel(q);
            meshQuality = q;
        }
        GuiColorMesh b =
                new GuiColorMesh(
                        VertexFormat.Mode.TRIANGLES,
                        transit
                                ? tunnel.length + q.particles
                                : (q.spirals + 4) * q.segments * 6 + q.particles * 3 + 360);
        if (transit) {
            drawTunnel(b, w, h, t * motion, c, s.isFxReverse());
        }
        float cx = w * .5f, cy = h * .5f, base = Math.min(w, h);
        float a = transit ? 1f : intensity;
        float phase = t * motion;
        if (!transit) {
            float core = base * (transit ? .08f : .018f + .09f * a);
            disc(b, cx, cy, core * 3.5f, c, .19f * a);
            disc(b, cx, cy, core * .9f, c, .65f * a);
            disc(b, cx, cy, core * .42f, new float[] {.9f, .96f, 1}, .72f * a);
            for (int i = 0; i < q.spirals + 2; i++) {
                float r =
                        base
                                * (.08f
                                        + i * .055f
                                        + (transit
                                                ? 0
                                                : TeleportAnimationTimeline.arrival(s.getFxType())
                                                        ? p * .55f
                                                        : (1 - p) * .09f));
                ring(
                        b,
                        cx,
                        cy,
                        r,
                        Math.max(1, base * .006f),
                        phase * (i % 2 == 0 ? 1 : -1) + i,
                        q.segments,
                        c,
                        .32f * a);
            }
        }
        for (int i = 0; i < (transit ? Math.max(16, q.particles / 4) : q.particles); i++) {
            float[] star = STARS[i];
            float angle =
                    star[0] * TAU + phase * (.14f + star[1] * .35f) * (s.isFxReverse() ? -1 : 1);
            float travel = fract(star[2] + phase * (.17f + star[3] * .32f));
            if (TeleportAnimationTimeline.charge(s.getFxType())) travel = 1 - travel;
            float radius = (.02f + travel * travel * .85f) * Math.max(w, h);
            float dx = (float) Math.cos(angle), dy = (float) Math.sin(angle);
            float x = cx + dx * radius, y = cy + dy * radius;
            float len = (2 + travel * travel * (transit ? 60 : 22)) * motion;
            float width = .5f + star[1] * 1.3f;
            float alpha = (.14f + .48f * star[3]) * a * (.35f + .65f * travel);
            v(b, x - dy * width, y + dx * width, c, alpha);
            v(b, x + dy * width, y - dx * width, c, alpha);
            v(b, x - dx * len, y - dy * len, c, 0);
        }
        if (TeleportAnimationTimeline.arrival(s.getFxType())) {
            ring(
                    b,
                    cx,
                    cy,
                    base * (.04f + p * .9f),
                    base * .012f,
                    0,
                    q.segments,
                    c,
                    .65f * (1 - p));
        }
        if (TeleportRenderSettings.flashes && !transit) {
            float flash =
                    TeleportAnimationTimeline.charge(s.getFxType())
                            ? Math.max(0, (p - .9f) * 10)
                            : Math.max(0, 1 - p * 8);
            quad(b, 0, 0, w, h, c[0], c[1], c[2], flash * .2f);
        }

        b.submit(graphics);
    }

    private static void drawTunnel(
            GuiColorMesh mesh, int w, int h, float t, float[] color, boolean reverse) {
        float phase = t * 7 % TUNNEL_LENGTH;
        float spin = t * .34f * (reverse ? -1 : 1);
        float sin = (float) Math.sin(spin);
        float cos = (float) Math.cos(spin);
        float focal = (float) (h * .5 / Math.tan(Math.toRadians(75) / 2));
        for (int repeat = 1; repeat >= 0; repeat--) {
            float offset = repeat * TUNNEL_LENGTH - phase;
            for (int i = tunnel.length - 3; i >= 0; i -= 3) {
                if (offset + Math.min(tunnel[i].z, Math.min(tunnel[i + 1].z, tunnel[i + 2].z))
                        <= .4f) {
                    continue;
                }
                for (int j = i; j < i + 3; j++) {
                    TunnelVertex v = tunnel[j];
                    float scale = focal / (offset + v.z);
                    mesh.vertex(
                            w * .5f + (v.x * cos - v.y * sin) * scale,
                            h * .5f - (v.x * sin + v.y * cos) * scale,
                            argb(color[0], color[1], color[2], v.alpha));
                }
            }
        }
    }

    private static TunnelVertex[] buildTunnel(TeleportRenderSettings.Quality q) {
        List<TunnelVertex> b = new ArrayList<>();
        int seg = q.segments;
        for (int k = 0; k < 24; k++) {
            float z = -1 - k * 2.6f, r = 3.2f + .28f * (float) Math.sin(k * TAU / 24 * 3);
            for (int j = 0; j < seg; j++) {
                float a = j * TAU / seg, beta = (j + 1) * TAU / seg;
                float shade =
                        .12f
                                + .48f
                                        * (.5f
                                                + .5f
                                                        * (float)
                                                                Math.sin(
                                                                        j * TAU / seg * 5
                                                                                + k * TAU / 24
                                                                                        * 3));
                tubeQuad(b, a, beta, r, r + .065f, z, z - .22f, shade);
            }
        }
        for (int arm = 0; arm < q.spirals; arm++)
            for (int k = 0; k < seg * 3; k++) {
                float a = k * TAU * 3 / (seg * 3) + arm * TAU / q.spirals,
                        an = (k + 1) * TAU * 3 / (seg * 3) + arm * TAU / q.spirals;
                float z = -1 - k * 62.4f / (seg * 3), zn = -1 - (k + 1) * 62.4f / (seg * 3);
                tubeQuad(b, a, an, 3.0f, 3.13f, z, zn, .48f);
            }
        for (int i = 0; i < q.particles; i++) {
            float[] star = STARS[i];
            float a = star[0] * TAU, r = 1.7f + star[1] * 2.3f, z = -2 - star[2] * 61;
            float x = (float) Math.cos(a) * r, y = (float) Math.sin(a) * r;
            add(b, x - .018f, y, z, .48f);
            add(b, x + .018f, y, z, .48f);
            add(b, x, y, z - 1.2f - star[3] * 2, 0);
        }

        return b.toArray(TunnelVertex[]::new);
    }

    private static void tubeQuad(
            List<TunnelVertex> b,
            float a,
            float d,
            float r,
            float rr,
            float z,
            float zz,
            float alpha) {
        float x = (float) Math.cos(a),
                y = (float) Math.sin(a),
                u = (float) Math.cos(d),
                v = (float) Math.sin(d);
        add(b, x * r, y * r, z, alpha);
        add(b, u * r, v * r, zz, alpha);
        add(b, u * rr, v * rr, zz, .03f);
        add(b, x * r, y * r, z, alpha);
        add(b, u * rr, v * rr, zz, .03f);
        add(b, x * rr, y * rr, z, .03f);
    }

    private static void ring(
            GuiColorMesh b,
            float x,
            float y,
            float r,
            float width,
            float phase,
            int n,
            float[] c,
            float alpha) {
        for (int i = 0; i < n; i++) {
            float a = phase + i * TAU / n, d = phase + (i + .8f) * TAU / n;
            float x1 = (float) Math.cos(a),
                    y1 = (float) Math.sin(a),
                    x2 = (float) Math.cos(d),
                    y2 = (float) Math.sin(d);
            v(b, x + x1 * r, y + y1 * r, c, alpha);
            v(b, x + x2 * r, y + y2 * r, c, alpha);
            v(b, x + x2 * (r + width), y + y2 * (r + width), c, 0);
            v(b, x + x1 * r, y + y1 * r, c, alpha);
            v(b, x + x2 * (r + width), y + y2 * (r + width), c, 0);
            v(b, x + x1 * (r + width), y + y1 * (r + width), c, 0);
        }
    }

    private static void disc(GuiColorMesh b, float x, float y, float r, float[] c, float a) {
        for (int i = 0; i < 40; i++) {
            float p = i * TAU / 40, q = (i + 1) * TAU / 40;
            v(b, x, y, c, a);
            v(b, x + (float) Math.cos(p) * r, y + (float) Math.sin(p) * r, c, 0);
            v(b, x + (float) Math.cos(q) * r, y + (float) Math.sin(q) * r, c, 0);
        }
    }

    private static void quad(
            GuiColorMesh b,
            float x,
            float y,
            float u,
            float z,
            float r,
            float g,
            float bl,
            float a) {
        float[] c = {r, g, bl};
        v(b, x, y, c, a);
        v(b, u, y, c, a);
        v(b, u, z, c, a);
        v(b, x, y, c, a);
        v(b, u, z, c, a);
        v(b, x, z, c, a);
    }

    private static void add(List<TunnelVertex> mesh, float x, float y, float z, float alpha) {
        mesh.add(new TunnelVertex(x, y, -z, alpha));
    }

    private static float fract(float value) {
        return value - (float) Math.floor(value);
    }

    private static int color(float value) {
        return Math.max(0, Math.min(255, (int) (value * 255)));
    }

    private static int argb(float r, float g, float b, float a) {
        return color(a) << 24 | color(r) << 16 | color(g) << 8 | color(b);
    }

    private static void v(GuiColorMesh mesh, float x, float y, float[] rgb, float alpha) {
        mesh.vertex(x, y, argb(rgb[0], rgb[1], rgb[2], alpha));
    }
}
