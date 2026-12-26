package com.denfop.client.machinehud;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import org.joml.Matrix4f;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.util.Arrays;

final class HudGpuMesh implements AutoCloseable {
    private static final int RECT = 5;
    private static final Matrix4f VIEW = new Matrix4f();
    private final boolean dynamic;
    private int[] current = new int[128], pending = new int[128];
    private int size, written;
    private boolean dirty = true;
    private VertexBuffer buffer;
    private static boolean gpuFailed;

    HudGpuMesh(boolean dynamic) {
        this.dynamic = dynamic;
    }

    void begin() {
        written = 0;
    }

    void fill(int x, int y, int x2, int y2, int color) {
        if (x == x2 || y == y2)
            return;
        if (written + RECT > pending.length)
            pending = Arrays.copyOf(pending, pending.length * 2);
        pending[written++] = Math.min(x, x2);
        pending[written++] = Math.min(y, y2);
        pending[written++] = Math.max(x, x2);
        pending[written++] = Math.max(y, y2);
        pending[written++] = color;
    }

    void finish() {
        if (size == written && Arrays.equals(current, 0, size, pending, 0, written))
            return;
        int[] old = current;
        current = pending;
        pending = old;
        size = written;
        dirty = true;
    }

    private void uploadIfNeeded() {
        if (size == 0)
            return;
        if (buffer == null || buffer.isInvalid()) {
            if (buffer != null)
                buffer.close();
            buffer = new VertexBuffer(dynamic ? VertexBuffer.Usage.DYNAMIC : VertexBuffer.Usage.STATIC);
            dirty = true;
        }
        if (!dirty)
            return;
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < size; i += RECT) {
            int x = current[i], y = current[i + 1], x2 = current[i + 2],
                    y2 = current[i + 3], c = current[i + 4];
            vertex(builder, x, y2, c);
            vertex(builder, x2, y2, c);
            vertex(builder, x2, y, c);
            vertex(builder, x, y, c);
        }
        BufferBuilder.RenderedBuffer mesh = builder.end();
        boolean handed = false;
        try {
            buffer.bind();
            handed = true;
            buffer.upload(mesh);
        }
        finally {
            if (!handed)
                mesh.release();
            VertexBuffer.unbind();
        }
        dirty = false;
    }

    private static void vertex(BufferBuilder builder, int x, int y, int c) {
        int r = (c >>> 16) & 255, g = (c >>> 8) & 255, b = c & 255,
                a = (c >>> 24) & 255;
        builder.vertex(x, y, 0).color(r, g, b, a).endVertex();
    }

    private void draw(Matrix4f view, ShaderInstance shader) {
        if (size == 0 || buffer == null)
            return;
        try {
            buffer.bind();
            buffer.drawWithShader(view, RenderSystem.getProjectionMatrix(), shader);
        }
        finally {
            VertexBuffer.unbind();
        }
    }

    static boolean drawAll(PoseStack pose, HudGpuMesh frame, HudGpuMesh scan, HudGpuMesh structure, HudGpuMesh gauges) {
        RenderSystem.assertOnRenderThread();
        if (gpuFailed)
            return false;
        ShaderInstance shader = GameRenderer.getPositionColorShader();
        if (shader == null)
            return false;

        try {
            frame.uploadIfNeeded();
            scan.uploadIfNeeded();
            structure.uploadIfNeeded();
            gauges.uploadIfNeeded();
        } catch (RuntimeException failure) {
            gpuFailed = true;
            com.denfop.IUCore.LOGGER.warn("Machine HUD GPU upload failed; using native GUI rendering", failure);
            return false;
        }
        Matrix4f matrix = VIEW;
        matrix.set(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean mask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int sr = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dr = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int sa = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), da = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        var oldShader = RenderSystem.getShader();
        float[] oldColor = RenderSystem.getShaderColor();
        float r = oldColor[0], g = oldColor[1], b = oldColor[2],
                a = oldColor[3];
        try {
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            frame.draw(matrix, shader);
            scan.draw(matrix, shader);
            structure.draw(matrix, shader);
            gauges.draw(matrix, shader);
        } finally {
            VertexBuffer.unbind();
            RenderSystem.setShader(() -> oldShader);
            RenderSystem.setShaderColor(r, g, b, a);
            GlStateManager._blendFuncSeparate(sr, dr, sa, da);
            RenderSystem.depthMask(mask);
            if (depth)
                RenderSystem.enableDepthTest();
            else
                RenderSystem.disableDepthTest();
            if (blend)
                RenderSystem.enableBlend();
            else
                RenderSystem.disableBlend();
            if (cull)
                RenderSystem.enableCull();
            else
                RenderSystem.disableCull();
        }
        return true;
    }

    void drawFallback(GuiGraphics g) {
        for (int i = 0; i < size; i += RECT)
            g.fill(current[i], current[i + 1], current[i + 2], current[i + 3], current[i + 4]);
    }

    @Override
    public void close() {
        if (buffer != null) {
            buffer.close();
            buffer = null;
        }
        size = written = 0;
        dirty = true;
        gpuFailed = false;
    }
}
