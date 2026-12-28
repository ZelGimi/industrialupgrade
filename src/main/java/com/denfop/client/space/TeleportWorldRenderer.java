package com.denfop.client.space;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;

final class TeleportWorldRenderer {
    record Effect(
            Vec3 offset,
            boolean arrival,
            boolean reverse,
            float progress,
            float seconds,
            boolean showSilhouette) {}

    private static final float TAU = (float) (Math.PI * 2);

    private TeleportWorldRenderer() {}

    static void render(Matrix4f m, VertexConsumer b, Effect fx) {
        int segments = Math.min(64, TeleportRenderSettings.quality.segments);
        float p = Math.clamp(fx.progress, 0f, 1f);
        float intensity = fx.arrival ? 1 - p : TeleportAnimationTimeline.smooth(p);
        float t = fx.seconds * (TeleportRenderSettings.motion ? 1 : .15f);
        float direction = fx.reverse ? -1 : 1;
        float[] color = fx.reverse ? new float[] {1, .25f, .5f} : new float[] {.22f, .75f, 1};
        for (int k = 0; k < 8; k++) {
            float a = k * TAU / 8, d = (k + 1) * TAU / 8;
            float r = .37f + .14f * intensity;
            float x = (float) Math.cos(a) * r,
                    z = (float) Math.sin(a) * r,
                    u = (float) Math.cos(d) * r,
                    v = (float) Math.sin(d) * r;
            vertex(b, m, x, 0, z, color, .02f);
            vertex(b, m, u, 0, v, color, .02f);
            vertex(b, m, u, 1.8f, v, color, .13f * intensity);
            vertex(b, m, x, 0, z, color, .02f);
            vertex(b, m, u, 1.8f, v, color, .13f * intensity);
            vertex(b, m, x, 1.8f, z, color, .13f * intensity);
        }
        for (int k = 0; k < 3; k++) {
            float radius = fx.arrival ? .65f + p * (1.4f + k * .18f) : 1.2f - .5f * p + .09f * k;
            float y = .22f + k * .66f + (float) Math.sin(t * 2 + k) * .10f;
            ring(
                    b,
                    m,
                    radius,
                    y,
                    .055f,
                    t * direction * (1 + k * .2f),
                    segments,
                    color,
                    .65f * intensity,
                    .24f * (k - 1));
        }
        if (fx.arrival)
            ring(b, m, .4f + p * 3.2f, .045f, .12f, 0, segments, color, .65f * (1 - p), 0);
        if (TeleportRenderSettings.modelEffects && fx.showSilhouette) {
            float dissolve =
                    fx.arrival ? Math.max(0, 1 - p * 3.3f) : Math.max(0, (p - .62f) / .38f);
            if (dissolve > 0) silhouette(b, m, dissolve, t, direction, color, fx.arrival);
        }
    }

    private static void ring(
            VertexConsumer b,
            Matrix4f m,
            float radius,
            float y,
            float width,
            float rot,
            int n,
            float[] c,
            float a,
            float tilt) {
        for (int k = 0; k < n; k++) {
            float p = k * TAU / n + rot, q = (k + .90f) * TAU / n + rot;
            float x = (float) Math.cos(p),
                    z = (float) Math.sin(p),
                    u = (float) Math.cos(q),
                    v = (float) Math.sin(q);
            vertex(b, m, x * radius, y + z * tilt, z * radius, c, a);
            vertex(b, m, u * radius, y + v * tilt, v * radius, c, a);
            vertex(b, m, u * (radius + width), y + v * tilt, v * (radius + width), c, 0);
            vertex(b, m, x * radius, y + z * tilt, z * radius, c, a);
            vertex(b, m, u * (radius + width), y + v * tilt, v * (radius + width), c, 0);
            vertex(b, m, x * (radius + width), y + z * tilt, z * (radius + width), c, 0);
        }
    }

    private static void silhouette(
            VertexConsumer b,
            Matrix4f m,
            float dissolve,
            float t,
            float direction,
            float[] c,
            boolean arrival) {
        int step = TeleportRenderSettings.quality == TeleportRenderSettings.Quality.LOW ? 2 : 1;
        for (int y = 0; y < 18; y += step)
            for (int x = -5; x <= 5; x += step) {
                boolean body =
                        y >= 14
                                ? Math.abs(x) <= 2
                                : y >= 7 ? Math.abs(x) <= 4 : Math.abs(x) <= 2 && x != 0;
                if (!body) continue;
                int seed = (x + 11) * 71 + y * 173;
                float n = (float) ((seed * 37 % 101) / 100.0);
                float a = TAU * n + direction * t * .7f,
                        spread = dissolve * dissolve * (.12f + .9f * n);
                float xx = x * .10f + (float) Math.cos(a) * spread,
                        yy = .08f + y * .1f + dissolve * .8f * n,
                        zz = (float) Math.sin(a) * spread;
                float size = .046f * (1 - .4f * dissolve);
                float alpha = (arrival ? .3f : .48f) * (1 - .60f * dissolve);
                vertex(b, m, xx - size, yy - size, zz, c, alpha);
                vertex(b, m, xx + size, yy - size, zz, c, alpha);
                vertex(b, m, xx, yy + size, zz, c, alpha);
                vertex(b, m, xx, yy - size, zz - size, c, alpha);
                vertex(b, m, xx, yy - size, zz + size, c, alpha);
                vertex(b, m, xx, yy + size, zz, c, alpha);
            }
    }

    private static int byteColor(float a) {
        return Math.max(0, Math.min(255, (int) (a * 255)));
    }

    private static void vertex(
            VertexConsumer b, Matrix4f m, float x, float y, float z, float[] c, float a) {
        b.addVertex(m, x, y, z)
                .setColor(byteColor(c[0]), byteColor(c[1]), byteColor(c[2]), byteColor(a));
    }
}
