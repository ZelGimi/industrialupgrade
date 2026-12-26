package com.denfop.client.intro;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class IntroMarkdownBlock {

    public abstract int getHeight(int width, Font font, IntroImageManager imageManager);

    public abstract void render(
            GuiGraphicsExtractor guiGraphics,
            Font font,
            IntroImageManager imageManager,
            int x,
            int y,
            int width,
            int mouseX,
            int mouseY,
            float partialTick
    );
}