package com.denfop.client.intro;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import static com.denfop.client.gui.GuiDraw.legacyTextColor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;

public final class IntroDrawUtil {

    private IntroDrawUtil() {
    }

    public static void drawPanel(GuiGraphicsExtractor guiGraphics, int x, int y, int width, int height, int fillColor, int borderColor) {
        guiGraphics.fill(x, y, x + width, y + height, fillColor);
        guiGraphics.fill(x, y, x + width, y + 1, borderColor);
        guiGraphics.fill(x, y + height - 1, x + width, y + height, borderColor);
        guiGraphics.fill(x, y, x + 1, y + height, borderColor);
        guiGraphics.fill(x + width - 1, y, x + width, y + height, borderColor);
    }

    public static boolean isMouseOver(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    public static void drawGeneratedBadge(GuiGraphicsExtractor guiGraphics, Font font, String label, int x, int y, int size) {
        int hash = label.hashCode();
        int base = 0xFF202A3A | (hash & 0x003F3F3F);
        int accent = 0xFF4F87FF | ((hash >> 3) & 0x000F0F0F);

        drawPanel(guiGraphics, x, y, size, size, base, accent);

        String initials = initials(label);
        int textWidth = font.width(initials);
        int textX = x + (size - textWidth) / 2;
        int textY = y + (size - font.lineHeight) / 2;
        guiGraphics.text(font, initials, textX, textY, 0xFFFFFFFF, false);
    }

    public static String initials(String label) {
        String[] parts = label.trim().split("\\s+");
        if (parts.length == 0) {
            return "?";
        }
        if (parts.length == 1) {
            String s = parts[0];
            return s.substring(0, Math.min(2, s.length())).toUpperCase();
        }
        String first = parts[0].isEmpty() ? "" : parts[0].substring(0, 1);
        String second = parts[1].isEmpty() ? "" : parts[1].substring(0, 1);
        return (first + second).toUpperCase();
    }

    public static void drawFittedImageBiased(
            GuiGraphicsExtractor guiGraphics,
            IntroRemoteImage image,
            int x,
            int y,
            int boxWidth,
            int boxHeight,
            float verticalBias,
            int color
    ) {
        if (!image.isReady() || image.getTiles().isEmpty() || boxWidth <= 0 || boxHeight <= 0) {
            return;
        }

        float scale = Math.min(boxWidth / (float) image.getWidth(), boxHeight / (float) image.getHeight());

        int finalWidth = Math.max(1, Math.round(image.getWidth() * scale));
        int finalHeight = Math.max(1, Math.round(image.getHeight() * scale));

        int freeX = boxWidth - finalWidth;
        int freeY = boxHeight - finalHeight;

        int drawX = x + freeX / 2;

        verticalBias = Mth.clamp(verticalBias, 0.0F, 1.0F);
        int drawY = y + Math.round(freeY * verticalBias);


        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(drawX, drawY);
        guiGraphics.pose().scale(scale, scale);

        for (IntroRemoteImage.Tile tile : image.getTiles()) {
            guiGraphics.blit(
                    RenderPipelines.GUI_TEXTURED, tile.getTextureLocation(),
                    tile.getX(),
                    tile.getY(),
                    0.0F,
                    0.0F,
                    tile.getWidth(),
                    tile.getHeight(),
                    tile.getWidth(),
                    tile.getHeight(),
                    color
            );
        }

        guiGraphics.pose().popMatrix();
    }

    public static void drawStretchedImage(GuiGraphicsExtractor guiGraphics, IntroRemoteImage image,
                                          int x, int y, int boxWidth, int boxHeight) {
        drawStretchedImage(guiGraphics, image, x, y, boxWidth, boxHeight, -1);
    }

    public static void drawStretchedImage(
            GuiGraphicsExtractor guiGraphics,
            IntroRemoteImage image,
            int x,
            int y,
            int boxWidth,
            int boxHeight,
            int color
    ) {
        if (!image.isReady() || image.getTiles().isEmpty() || boxWidth <= 0 || boxHeight <= 0) {
            return;
        }

        float scaleX = boxWidth / (float) image.getWidth();
        float scaleY = boxHeight / (float) image.getHeight();


        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(x, y);
        guiGraphics.pose().scale(scaleX, scaleY);

        for (IntroRemoteImage.Tile tile : image.getTiles()) {
            guiGraphics.blit(
                    RenderPipelines.GUI_TEXTURED, tile.getTextureLocation(),
                    tile.getX(),
                    tile.getY(),
                    0.0F,
                    0.0F,
                    tile.getWidth(),
                    tile.getHeight(),
                    tile.getWidth(),
                    tile.getHeight(),
                    color
            );
        }

        guiGraphics.pose().popMatrix();
    }

    public static void drawCoverImage(
            GuiGraphicsExtractor guiGraphics,
            IntroRemoteImage image,
            int x,
            int y,
            int boxWidth,
            int boxHeight
    ) {
        if (!image.isReady() || image.getTiles().isEmpty() || boxWidth <= 0 || boxHeight <= 0) {
            return;
        }

        float scale = Math.max(boxWidth / (float) image.getWidth(), boxHeight / (float) image.getHeight());

        int finalWidth = Math.max(1, Math.round(image.getWidth() * scale));
        int finalHeight = Math.max(1, Math.round(image.getHeight() * scale));

        int drawX = x + (boxWidth - finalWidth) / 2;
        int drawY = y + (boxHeight - finalHeight) / 2;


        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(drawX, drawY);
        guiGraphics.pose().scale(scale, scale);

        for (IntroRemoteImage.Tile tile : image.getTiles()) {
            guiGraphics.blit(
                    RenderPipelines.GUI_TEXTURED, tile.getTextureLocation(),
                    tile.getX(),
                    tile.getY(),
                    0.0F,
                    0.0F,
                    tile.getWidth(),
                    tile.getHeight(),
                    tile.getWidth(),
                    tile.getHeight()
            );
        }

        guiGraphics.pose().popMatrix();
    }

    public static void renderImageOrFallback(
            GuiGraphicsExtractor guiGraphics,
            Font font,
            IntroImageManager imageManager,
            String label,
            String source,
            int x,
            int y,
            int width,
            int height
    ) {
        IntroRemoteImage image = imageManager.get(source);
        if (image.isReady()) {
            drawFittedImage(guiGraphics, image, x, y, width, height);
            return;
        }

        drawGeneratedBadge(guiGraphics, font, label, x, y, Math.min(width, height));
    }

    public static void renderChipIcon(
            GuiGraphicsExtractor guiGraphics,
            Font font,
            IntroImageManager imageManager,
            String iconSource,
            String label,
            int x,
            int y,
            int size
    ) {
        if (iconSource != null && !iconSource.isBlank()) {
            IntroRemoteImage image = imageManager.get(iconSource);
            if (image.isReady()) {
                drawFittedImage(guiGraphics, image, x, y, size, size);
                return;
            }
        }

        drawGeneratedBadge(guiGraphics, font, label, x, y, size);
    }

    public static void drawFittedImage(
            GuiGraphicsExtractor guiGraphics,
            IntroRemoteImage image,
            int x,
            int y,
            int boxWidth,
            int boxHeight
    ) {
        if (!image.isReady() || image.getTiles().isEmpty() || boxWidth <= 0 || boxHeight <= 0) {
            return;
        }

        float scale = boxWidth / (float) image.getWidth();
        float scale1 = boxHeight / (float) image.getHeight();
        int finalWidth = Math.max(1, Math.round(image.getWidth() * scale));
        int finalHeight = Math.max(1, Math.round(image.getHeight() * scale));

        int drawX = x + (boxWidth - finalWidth) / 2;
        int drawY = y + (boxHeight - finalHeight) / 2;


        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(drawX, drawY);
        guiGraphics.pose().scale(scale, scale1);

        for (IntroRemoteImage.Tile tile : image.getTiles()) {
            guiGraphics.blit(
                    RenderPipelines.GUI_TEXTURED, tile.getTextureLocation(),
                    tile.getX(),
                    tile.getY(),
                    0.00f, 0.00f,
                    tile.getWidth(),
                    tile.getHeight(),
                    tile.getWidth(),
                    tile.getHeight()
            );
        }

        guiGraphics.pose().popMatrix();
    }

    public static int drawWrappedText(
            GuiGraphicsExtractor guiGraphics,
            Font font,
            String text,
            int x,
            int y,
            int width,
            int color
    ) {
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(Component.literal(text), width);
        int yy = y;
        for (net.minecraft.util.FormattedCharSequence line : lines) {
            guiGraphics.text(font, line, x, yy, legacyTextColor(color), false);
            yy += font.lineHeight;
        }
        return yy - y;
    }

    public static int drawScaledWrappedText(
            GuiGraphicsExtractor guiGraphics,
            Font font,
            String text,
            int x,
            int y,
            int width,
            int color,
            float scale
    ) {
        int wrapWidth = Math.max(10, Mth.floor(width / scale));
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(Component.literal(text), wrapWidth);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(x, y);
        guiGraphics.pose().scale(scale, scale);

        int localY = 0;
        for (net.minecraft.util.FormattedCharSequence line : lines) {
            guiGraphics.text(font, line, 0, localY, legacyTextColor(color), false);
            localY += font.lineHeight;
        }

        guiGraphics.pose().popMatrix();
        return Mth.ceil(localY * scale);
    }

    public static int getWrappedHeight(Font font, String text, int width) {
        return font.split(Component.literal(text), Math.max(1, width)).size() * font.lineHeight;
    }
}