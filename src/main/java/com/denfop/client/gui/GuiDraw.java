package com.denfop.client.gui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

import java.util.function.BiConsumer;

public final class GuiDraw {

    private GuiDraw() {}

    public static int legacyTextColor(int color) {
        return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
    }

    public static void fittedText(
            GuiGraphicsExtractor graphics,
            Font font,
            String text,
            int x,
            int y,
            int maxWidth,
            int color) {
        int width = font.width(text);
        int argb = legacyTextColor(color);
        if (width <= maxWidth) {
            graphics.text(font, text, x, y, argb, false);
            return;
        }
        float scale = (float) maxWidth / width;
        var pose = graphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(x, y + font.lineHeight * (1.0F - scale) / 2.0F);
            pose.scale(scale);
            graphics.text(font, text, 0, 0, argb, false);
        } finally {
            pose.popMatrix();
        }
    }

    public static void blitBlockAtlasRegion(
            GuiGraphicsExtractor graphics,
            float x,
            float y,
            float width,
            float height,
            float u0,
            float u1,
            float v0,
            float v1,
            int color) {
        var atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        blitAtlasRegion(
                graphics,
                atlas.getTextureView(),
                atlas.getSampler(),
                x,
                y,
                width,
                height,
                u0,
                u1,
                v0,
                v1,
                color);
    }

    public static void submitBlockAtlasBatch(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            BiConsumer<Matrix3x2fc, VertexConsumer> vertices) {
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.peekScissorStack();
        ScreenRectangle bounds = new ScreenRectangle(x, y, width, height).transformMaxBounds(pose);
        if (scissor != null) {
            bounds = bounds.intersection(scissor);
        }
        if (bounds != null) {
            var atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
            graphics.submitGuiElementRenderState(
                    new AtlasBatch(
                            pose,
                            TextureSetup.singleTexture(atlas.getTextureView(), atlas.getSampler()),
                            scissor,
                            bounds,
                            vertices));
        }
    }

    public static void blitAtlasRegion(
            GuiGraphicsExtractor graphics,
            GpuTextureView texture,
            GpuSampler sampler,
            float x,
            float y,
            float width,
            float height,
            float u0,
            float u1,
            float v0,
            float v1,
            int color) {
        if (width <= 0 || height <= 0) {
            return;
        }
        Matrix3x2f transform = new Matrix3x2f(graphics.pose()).translate(x, y).scale(width, height);
        graphics.submitGuiElementRenderState(
                new BlitRenderState(
                        RenderPipelines.GUI_TEXTURED,
                        TextureSetup.singleTexture(texture, sampler),
                        transform,
                        0,
                        0,
                        1,
                        1,
                        u0,
                        u1,
                        v0,
                        v1,
                        color,
                        graphics.peekScissorStack()));
    }

    public static void triangle(
            GuiGraphicsExtractor graphics,
            float x0,
            float y0,
            float x1,
            float y1,
            float x2,
            float y2,
            int color) {
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        int left = Mth.floor(Math.min(x0, Math.min(x1, x2)));
        int top = Mth.floor(Math.min(y0, Math.min(y1, y2)));
        int right = Mth.ceil(Math.max(x0, Math.max(x1, x2)));
        int bottom = Mth.ceil(Math.max(y0, Math.max(y1, y2)));
        ScreenRectangle scissor = graphics.peekScissorStack();
        ScreenRectangle bounds =
                new ScreenRectangle(left, top, right - left, bottom - top).transformMaxBounds(pose);
        if (scissor != null) {
            bounds = scissor.intersection(bounds);
        }
        if (bounds != null) {
            graphics.submitGuiElementRenderState(
                    new Triangle(pose, x0, y0, x1, y1, x2, y2, color, scissor, bounds));
        }
    }

    private record Triangle(
            Matrix3x2f pose,
            float x0,
            float y0,
            float x1,
            float y1,
            float x2,
            float y2,
            int color,
            ScreenRectangle scissorArea,
            ScreenRectangle bounds)
            implements GuiElementRenderState {
        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            consumer.addVertexWith2DPose(pose, x0, y0).setColor(color);
            consumer.addVertexWith2DPose(pose, x1, y1).setColor(color);
            consumer.addVertexWith2DPose(pose, x2, y2).setColor(color);

            consumer.addVertexWith2DPose(pose, x2, y2).setColor(color);
        }
    }

    private record AtlasBatch(
            Matrix3x2fc pose,
            TextureSetup textureSetup,
            ScreenRectangle scissorArea,
            ScreenRectangle bounds,
            BiConsumer<Matrix3x2fc, VertexConsumer> vertices)
            implements GuiElementRenderState {
        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI_TEXTURED;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            vertices.accept(pose, consumer);
        }
    }
}
