package com.denfop.client.vein;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import com.mojang.math.Vector4f;

public final class VeinGuiGraphics {
    private final PoseStack pose;

    public VeinGuiGraphics(PoseStack pose) {
        this.pose = pose;
    }

    public PoseStack pose() {
        return pose;
    }

    public int guiWidth() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    public void fill(int x, int y, int x2, int y2, int color) {
        GuiComponent.fill(pose, x, y, x2, y2, color);
    }

    public void drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        if (shadow)
            font.drawShadow(pose, text, x, y, color);
        else
            font.draw(pose, text, x, y, color);
    }

    public void drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        if (shadow)
            font.drawShadow(pose, text, x, y, color);
        else
            font.draw(pose, text, x, y, color);
    }

    public void drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        if (shadow)
            font.drawShadow(pose, text, x, y, color);
        else
            font.draw(pose, text, x, y, color);
    }

    public void drawCenteredString(Font font, String text, int x, int y, int color) {
        GuiComponent.drawCenteredString(pose, font, text, x, y, color);
    }

    public void drawCenteredString(Font font, Component text, int x, int y, int color) {
        GuiComponent.drawCenteredString(pose, font, text, x, y, color);
    }

    public void flush() {
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
    }

    public void blit(ResourceLocation id, int x, int y, int w, int h, float u, float v, int uw, int vh, int tw,
            int th) {
        RenderSystem.setShaderTexture(0, id);
        GuiComponent.blit(pose, x, y, w, h, u, v, uw, vh, tw, th);
    }

    public void renderItem(ItemStack item, int x, int y) {
        Vector4f point = new Vector4f(x, y, 0, 1);
        point.transform(pose.last().pose());
        Minecraft.getInstance().getItemRenderer().renderAndDecorateItem(item,(int) point.x(),(int) point.y());
    }

    public void enableScissor(int x, int y, int x2, int y2) {
        var window = Minecraft.getInstance().getWindow();
        double scale = window.getGuiScale();
        Vector4f a = new Vector4f(x, y, 0, 1), b = new Vector4f(x2, y2, 0, 1);
        a.transform(pose.last().pose());
        b.transform(pose.last().pose());
        int left = (int) Math.floor(Math.min(a.x(), b.x()) * scale),
                right = (int) Math.ceil(Math.max(a.x(), b.x()) * scale);
        int top = (int) Math.floor(Math.min(a.y(), b.y()) * scale),
                bottom = (int) Math.ceil(Math.max(a.y(), b.y()) * scale);
        RenderSystem.enableScissor(left, window.getHeight() - bottom, Math.max(0, right - left), Math.max(0,
                bottom - top));
    }

    public void disableScissor() {
        RenderSystem.disableScissor();
    }
}
