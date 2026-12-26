package com.denfop.client.ability;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

record AbilityHudArc(
        Matrix3x2f pose, float centerX, float centerY, float innerRadius, float outerRadius,
        float sweepDegrees, int segments, int color, @Nullable ScreenRectangle scissorArea,
        ScreenRectangle bounds
) implements GuiElementRenderState {
    static void submit(GuiGraphicsExtractor graphics, float centerX, float centerY,
                       float innerRadius, float outerRadius, float sweepDegrees, int segments, int color) {
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        int left = Mth.floor(centerX - outerRadius);
        int top = Mth.floor(centerY - outerRadius);
        int right = Mth.ceil(centerX + outerRadius);
        int bottom = Mth.ceil(centerY + outerRadius);
        ScreenRectangle bounds = new ScreenRectangle(left, top, right - left, bottom - top).transformMaxBounds(pose);
        ScreenRectangle scissor = graphics.peekScissorStack();
        if (scissor != null) {
            bounds = scissor.intersection(bounds);
        }
        if (bounds != null) {
            graphics.submitGuiElementRenderState(new AbilityHudArc(
                    pose, centerX, centerY, innerRadius, outerRadius, sweepDegrees, segments, color, scissor, bounds
            ));
        }
    }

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
        float radians = -Mth.HALF_PI;
        float cos = Mth.cos(radians);
        float sin = Mth.sin(radians);
        for (int i = 1; i <= segments; i++) {
            radians = (-90.0F + sweepDegrees * (i / (float) segments)) * Mth.DEG_TO_RAD;
            float nextCos = Mth.cos(radians);
            float nextSin = Mth.sin(radians);

            vertex(consumer, cos, sin, outerRadius);
            vertex(consumer, cos, sin, innerRadius);
            vertex(consumer, nextCos, nextSin, innerRadius);
            vertex(consumer, nextCos, nextSin, outerRadius);
            cos = nextCos;
            sin = nextSin;
        }
    }

    private void vertex(VertexConsumer consumer, float cos, float sin, float radius) {
        consumer.addVertexWith2DPose(pose, centerX + cos * radius, centerY + sin * radius).setColor(color);
    }
}
