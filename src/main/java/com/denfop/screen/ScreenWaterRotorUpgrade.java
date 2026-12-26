package com.denfop.screen;

import net.minecraft.client.input.MouseButtonEvent;
import com.denfop.Constants;
import com.denfop.containermenu.ContainerMenuWaterRotorUpgrade;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public class ScreenWaterRotorUpgrade<T extends ContainerMenuWaterRotorUpgrade> extends ScreenMain<ContainerMenuWaterRotorUpgrade> {

    public final ContainerMenuWaterRotorUpgrade container;
    public final Identifier background = Identifier.tryBuild(Constants.TEXTURES, "textures/gui/guiwater_rotor_upgrade.png");
    public final Identifier rotors_gui = Identifier.tryBuild(Constants.TEXTURES, "textures/gui/guirotors.png");

    public ScreenWaterRotorUpgrade(ContainerMenuWaterRotorUpgrade guiContainer) {
        super(guiContainer);
        this.container = guiContainer;
        this.componentList.clear();

    }


    @Override
    protected void drawGuiContainerBackgroundLayer(GuiGraphicsExtractor poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        super.drawGuiContainerBackgroundLayer(poseStack, partialTicks, mouseX, mouseY);
        if (!this.container.base.rotor_slot.isEmpty()) {
            int tint = this.container.base.getRotor().getColor().getRGB() | 0xFF000000;
            int x = guiLeft + 49;
            int y = guiTop + 5;
            poseStack.blit(RenderPipelines.GUI_TEXTURED, background, x, y, 177, 81, 78, 78, 256, 256, tint);
            poseStack.blit(RenderPipelines.GUI_TEXTURED, background, x, y, 177, 0, 78, 78, 256, 256, tint);
        }
    }

    @Override
    protected void onIndustrialClick(MouseButtonEvent mouseEvent, boolean doubleClick) {
        super.onIndustrialClick(mouseEvent, doubleClick);
    }

    @Override
    protected Identifier getTexture() {
        return background;
    }

    void setTexture(Identifier resourceLocation) {
        bindTexture(resourceLocation);
    }

    protected void drawBackgroundAndTitle(GuiGraphicsExtractor poseStack, float partialTicks, int mouseX, int mouseY) {
        this.bindTexture();
        this.drawTexturedModalRect(poseStack, this.guiLeft, this.guiTop, 0, 0, this.imageWidth, this.imageHeight);
    }

}
