package com.denfop.client.gui;

import com.denfop.Constants;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class GuiColorMesh implements GuiElementRenderState {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/gui_color_mesh"))
            .withCull(false)
            .build();

    private final VertexFormat.Mode mode;
    private float[] x;
    private float[] y;
    private int[] color;
    private int count;
    private float minX = Float.POSITIVE_INFINITY;
    private float minY = Float.POSITIVE_INFINITY;
    private float maxX = Float.NEGATIVE_INFINITY;
    private float maxY = Float.NEGATIVE_INFINITY;
    private @Nullable Matrix3x2f pose;
    private @Nullable ScreenRectangle scissor;
    private @Nullable ScreenRectangle bounds;
    private float lineHalfWidth;

    public GuiColorMesh(VertexFormat.Mode mode, int estimate) {
        this.mode = mode;
        x = new float[estimate];
        y = new float[estimate];
        color = new int[estimate];
    }

    @SubscribeEvent
    public static void registerPipeline(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(PIPELINE);
    }

    public void vertex(float vx, float vy, int argb) {
        if (pose != null) throw new IllegalStateException("The GUI mesh has already been submitted");
        if (count == x.length) {
            int capacity = Math.max(4, count * 2);
            x = Arrays.copyOf(x, capacity);
            y = Arrays.copyOf(y, capacity);
            color = Arrays.copyOf(color, capacity);
        }
        x[count] = vx;
        y[count] = vy;
        color[count++] = argb;
        minX = Math.min(minX, vx);
        minY = Math.min(minY, vy);
        maxX = Math.max(maxX, vx);
        maxY = Math.max(maxY, vy);
    }

    public void submit(GuiGraphicsExtractor graphics) {
        if (count < 2) return;
        if (pose != null) throw new IllegalStateException("The GUI mesh has already been submitted");
        Matrix3x2f transform = new Matrix3x2f(graphics.pose());
        lineHalfWidth = mode == VertexFormat.Mode.DEBUG_LINE_STRIP || mode == VertexFormat.Mode.DEBUG_LINES
                ? 0.5f / Minecraft.getInstance().getWindow().getGuiScale() : 0f;
        int left = Mth.floor(minX - lineHalfWidth);
        int top = Mth.floor(minY - lineHalfWidth);
        int right = Mth.ceil(maxX + lineHalfWidth);
        int bottom = Mth.ceil(maxY + lineHalfWidth);
        if (right <= left || bottom <= top) return;
        ScreenRectangle area = new ScreenRectangle(left, top, right - left, bottom - top).transformMaxBounds(transform);
        if (lineHalfWidth > 0) {
            area = new ScreenRectangle(area.left() - 1, area.top() - 1, area.width() + 2, area.height() + 2);
        }
        scissor = graphics.peekScissorStack();
        bounds = scissor == null ? area : scissor.intersection(area);
        if (bounds != null) {
            pose = transform;
            graphics.submitGuiElementRenderState(this);
        }
    }

    @Override
    public void buildVertices(VertexConsumer consumer) {

        switch (mode) {
            case QUADS -> {
                for (int i = 0; i + 3 < count; i += 4) quad(consumer, i, i + 1, i + 2, i + 3);
            }
            case TRIANGLES -> {
                for (int i = 0; i + 2 < count; i += 3) quad(consumer, i, i + 1, i + 2, i + 2);
            }
            case TRIANGLE_FAN -> {
                for (int i = 1; i + 1 < count; i++) quad(consumer, 0, i, i + 1, i + 1);
            }
            case TRIANGLE_STRIP -> {
                for (int i = 0; i + 2 < count; i++) quad(consumer, i, i + 1, i + 2, i + 2);
            }
            case DEBUG_LINES -> {
                for (int i = 0; i + 1 < count; i += 2) line(consumer, i, i + 1);
            }
            case DEBUG_LINE_STRIP -> {
                for (int i = 0; i + 1 < count; i++) line(consumer, i, i + 1);
            }
            default -> throw new IllegalArgumentException("Unsupported GUI mesh topology: " + mode);
        }
    }

    private void quad(VertexConsumer consumer, int a, int b, int c, int d) {
        emit(consumer, x[a], y[a], color[a]);
        emit(consumer, x[b], y[b], color[b]);
        emit(consumer, x[c], y[c], color[c]);
        emit(consumer, x[d], y[d], color[d]);
    }

    private void line(VertexConsumer consumer, int a, int b) {
        float ax = pose.m00() * x[a] + pose.m10() * y[a] + pose.m20();
        float ay = pose.m01() * x[a] + pose.m11() * y[a] + pose.m21();
        float bx = pose.m00() * x[b] + pose.m10() * y[b] + pose.m20();
        float by = pose.m01() * x[b] + pose.m11() * y[b] + pose.m21();
        float dx = bx - ax;
        float dy = by - ay;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length == 0f) return;
        float nx = -dy * lineHalfWidth / length;
        float ny = dx * lineHalfWidth / length;
        consumer.addVertex(ax + nx, ay + ny, 0).setColor(color[a]);
        consumer.addVertex(ax - nx, ay - ny, 0).setColor(color[a]);
        consumer.addVertex(bx - nx, by - ny, 0).setColor(color[b]);
        consumer.addVertex(bx + nx, by + ny, 0).setColor(color[b]);
    }

    private void emit(VertexConsumer consumer, float px, float py, int argb) {
        consumer.addVertexWith2DPose(pose, px, py).setColor(argb);
    }

    @Override
    public RenderPipeline pipeline() { return PIPELINE; }

    @Override
    public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

    @Override
    public @Nullable ScreenRectangle scissorArea() { return scissor; }

    @Override
    public @Nullable ScreenRectangle bounds() { return bounds; }
}
