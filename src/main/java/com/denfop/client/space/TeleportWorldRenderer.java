package com.denfop.client.space;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import java.util.List;

public final class TeleportWorldRenderer {
    public record Effect(Player player, boolean arrival, boolean reverse, float progress, float seconds) {}
    private static final float TAU = (float)(Math.PI * 2);

    private TeleportWorldRenderer() {}

    public static void render(PoseStack pose, Vec3 camera, List<Effect> effects, float partialTick) {
        if (effects.isEmpty())
            return;
        TeleportRenderSettings.load();
        int segments = Math.min(64, TeleportRenderSettings.quality.segments);
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST),
                blend = GL11.glIsEnabled(GL11.GL_BLEND), cull = GL11.glIsEnabled(GL11.GL_CULL_FACE),
                mask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int sr = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dr = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB),
                sa = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA),
                da = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        var oldShader = RenderSystem.getShader();
        float[] oldColor = RenderSystem.getShaderColor().clone();
        try {
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            for (Effect fx : effects) {
                Player player = fx.player;
                float p = Math.max(0, Math.min(1, fx.progress));
                float intensity = fx.arrival ? 1 - p : TeleportAnimationTimeline.smooth(p);
                float t = fx.seconds * (TeleportRenderSettings.motion ? 1 : .15f),
                        direction = fx.reverse ? -1 : 1;
                float[] color = fx.reverse ? new float[]{1, .25f, .5f} : new float[]{.22f, .75f, 1};
                Vec3 pos = player.getPosition(partialTick).subtract(camera);
                pose.pushPose();
                try {
                    pose.translate(pos.x, pos.y, pos.z);
                    Matrix4f m = pose.last().pose();

                    for (int k = 0; k < 8; k++) {
                        float a = k * TAU / 8, d = (k + 1) * TAU / 8;
                        float r = .37f + .14f * intensity;
                        float x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r,
                                u = (float) Math.cos(d) * r, v = (float) Math.sin(d) * r;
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
                        ring(b, m, radius, y, .055f, t * direction * (1 + k * .2f), segments, color, .65f * intensity,
                                .24f * (k - 1));
                    }
                    if (fx.arrival)
                        ring(b, m, .4f + p * 3.2f, .045f, .12f, 0, segments, color, .65f * (1 - p), 0);
                    boolean local = player == Minecraft.getInstance().player;
                    if (TeleportRenderSettings.modelEffects && (!local || !Minecraft.getInstance().options.getCameraType()
                            .isFirstPerson())) {
                        float dissolve = fx.arrival ? Math.max(0, 1 - p * 3.3f) : Math.max(0,(p - .62f) / .38f);
                        if (dissolve > 0)
                            silhouette(b, m, dissolve, t, direction, color, fx.arrival);
                    }
                } finally {
                    pose.popPose();
                }
            }
            BufferUploader.drawWithShader(b.end());
        } finally {
            RenderSystem.setShader(() -> oldShader);
            RenderSystem.setShaderColor(oldColor[0], oldColor[1], oldColor[2], oldColor[3]);
            com.mojang.blaze3d.platform.GlStateManager._blendFuncSeparate(sr, dr, sa, da);
            RenderSystem.depthMask(mask);
            if (depth)
                RenderSystem.enableDepthTest();
            else
                RenderSystem.disableDepthTest();
            if (cull)
                RenderSystem.enableCull();
            else
                RenderSystem.disableCull();
            if (blend)
                RenderSystem.enableBlend();
            else
                RenderSystem.disableBlend();
        }
    }

    private static void ring(BufferBuilder b, Matrix4f m, float radius, float y, float width, float rot, int n,
            float[] c, float a, float tilt) {
        for (int k = 0; k < n; k++) {
            float p = k * TAU / n + rot, q = (k + .90f) * TAU / n + rot;
            float x = (float) Math.cos(p), z = (float) Math.sin(p),
                    u = (float) Math.cos(q), v = (float) Math.sin(q);
            vertex(b, m, x * radius, y + z * tilt, z * radius, c, a);
            vertex(b, m, u * radius, y + v * tilt, v * radius, c, a);
            vertex(b, m, u * (radius + width), y + v * tilt, v * (radius + width), c, 0);
            vertex(b, m, x * radius, y + z * tilt, z * radius, c, a);
            vertex(b, m, u * (radius + width), y + v * tilt, v * (radius + width), c, 0);
            vertex(b, m, x * (radius + width), y + z * tilt, z * (radius + width), c, 0);
        }
    }

    private static void silhouette(BufferBuilder b, Matrix4f m, float dissolve, float t, float direction, float[] c,
            boolean arrival) {
        int step = TeleportRenderSettings.quality == TeleportRenderSettings.Quality.LOW ? 2 : 1;
        for (int y = 0; y < 18; y += step)
            for (int x = -5; x <= 5; x += step) {
                boolean body = y >= 14 ? Math.abs(x) <= 2 : y >= 7 ? Math.abs(x) <= 4 : Math.abs(x) <= 2 && x != 0;
                if (!body)
                    continue;
                int seed = (x + 11) * 71 + y * 173;
                float n = (float)((seed * 37 % 101) / 100.0);
                float a = TAU * n + direction * t * .7f, spread = dissolve * dissolve * (.12f + .9f * n);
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
        return Math.max(0, Math.min(255,(int)(a * 255)));
    }

    private static void vertex(BufferBuilder b, Matrix4f m, float x, float y, float z, float[] c, float a) {
        b.vertex(m, x, y, z).color(byteColor(c[0]), byteColor(c[1]), byteColor(c[2]), byteColor(a)).endVertex();
    }
}
