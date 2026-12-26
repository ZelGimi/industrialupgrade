package com.denfop.items.armour.special;

import com.denfop.client.gui.GuiColorMesh;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ColorPickerRenderUtil {

    private ColorPickerRenderUtil() {
    }

    public static void drawPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int fillColor, int borderColor) {
        graphics.fill(x, y, x + width, y + height, fillColor);
        drawBorder(graphics, x, y, width, height, borderColor);
    }

    public static void drawInsetPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int fillColor, int borderColor) {
        graphics.fill(x, y, x + width, y + height, fillColor);
        drawBorder(graphics, x, y, width, height, borderColor);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 2, 0x1FFFFFFF);
        graphics.fill(x + 1, y + 1, x + 2, y + height - 1, 0x14FFFFFF);
    }

    public static void drawBorder(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }

    public static void drawCheckerboard(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        final int size = 4;
        for (int yy = 0; yy < height; yy += size) {
            for (int xx = 0; xx < width; xx += size) {
                boolean odd = (((xx / size) + (yy / size)) & 1) == 0;
                int color = odd ? 0xFF2A2F38 : 0xFF20252E;
                graphics.fill(x + xx, y + yy, Math.min(x + xx + size, x + width), Math.min(y + yy + size, y + height), color);
            }
        }
    }

    public static void drawGradientRect(GuiGraphicsExtractor graphics, float x, float y, float width, float height,
                                        int topLeft, int topRight, int bottomRight, int bottomLeft) {
        if (width <= 0 || height <= 0) return;
        GuiColorMesh mesh = new GuiColorMesh(VertexFormat.Mode.QUADS, 4);
        mesh.vertex(x, y, topLeft);
        mesh.vertex(x, y + height, bottomLeft);
        mesh.vertex(x + width, y + height, bottomRight);
        mesh.vertex(x + width, y, topRight);
        mesh.submit(graphics);
    }

    public static void drawHorizontalGradient(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int leftColor, int rightColor) {
        drawGradientRect(graphics, x, y, width, height, leftColor, rightColor, rightColor, leftColor);
    }

    public static void drawVerticalGradient(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int topColor, int bottomColor) {
        drawGradientRect(graphics, x, y, width, height, topColor, topColor, bottomColor, bottomColor);
    }
}
