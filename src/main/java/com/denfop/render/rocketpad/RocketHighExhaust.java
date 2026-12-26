package com.denfop.render.rocketpad;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

public final class RocketHighExhaust {
    private static final int SEGMENTS = 12;
    private static final float[] COS = new float[SEGMENTS + 1],
            SIN = new float[SEGMENTS + 1];
    private static final float[] RING = {0, 0.22f, 0.60f, 1};
    private static final float[] WIDTH = {0.7f, 1, 0.67f, 0.02f};
    private static final int[][] COLORS = {{255, 90, 20}, {255, 178, 55}, {255, 250, 213}};
    static {
        for (int i = 0; i <= SEGMENTS; i++) {
            COS[i] = (float) Math.cos(i * 2 * Math.PI / SEGMENTS);
            SIN[i] = (float) Math.sin(i * 2 * Math.PI / SEGMENTS);
        }
    }

    private RocketHighExhaust() {}

    public static void render(PoseStack pose, MultiBufferSource buffers, int tier, double age, double thrust,
            double height, double distance) {
        if (thrust <= 0.01 || distance > 160 * 160)
            return;
        float flicker = (float)(0.95 + 0.05 * Math.sin(age * 2.8));
        float length = (float) Math.min(0.10 + height,(2.4 + tier * 0.45) * thrust * flicker);
        float radius = (float)((0.25 + tier * 0.045) * (0.65 + 0.35 * thrust));
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        int step = distance > 96 * 96 ? 2 : 1;
        for (int layer = 0; layer < 3; layer++) {
            float scale = 1 - layer * 0.29f;
            float len = length * (1 - layer * 0.23f);
            int[] c = COLORS[layer];
            for (int k = 0; k < 3; k++)
                for (int i = 0; i < SEGMENTS; i += step) {
                    int n = i + step;
                    emit(vc, pose, i, k, radius * scale, len, c, thrust, layer);
                    emit(vc, pose, n, k, radius * scale, len, c, thrust, layer);
                    emit(vc, pose, n, k + 1, radius * scale, len, c, thrust, layer);
                    emit(vc, pose, i, k + 1, radius * scale, len, c, thrust, layer);
                }
        }
    }

    private static void emit(VertexConsumer vc, PoseStack pose, int i, int ring, float radius, float len, int[] c,
            double strength, int layer) {
        float x = COS[i] * radius * WIDTH[ring], y = -len * RING[ring],
                z = SIN[i] * radius * WIDTH[ring];
        int r = c[0], g = c[1], b = c[2], a = (int)((layer == 2 ? 195 : layer == 1 ? 125 : 80) * strength * (1
                - RING[ring]));
        vc.vertex(pose.last().pose(), x, y, z).color(r, g, b, a).endVertex();
    }
}
