package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.containermenu.ContainerMenuSteamTurbineRod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class ScreenSteamTurbineRod<T extends ContainerMenuSteamTurbineRod> extends ScreenMain<ContainerMenuSteamTurbineRod> {


    public ScreenSteamTurbineRod(ContainerMenuSteamTurbineRod guiContainer) {
        super(guiContainer);
        this.componentList.clear();

    }

    @Override
    protected Identifier getTexture() {
        return Identifier.tryBuild(Constants.TEXTURES, "textures/gui/guisteamturbine_blades.png");

    }


    @Override
    protected void drawGuiContainerBackgroundLayer(GuiGraphicsExtractor poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        super.drawGuiContainerBackgroundLayer(poseStack, partialTicks, mouseX, mouseY);
        this.bindTexture();


    }

    protected void drawBackgroundAndTitle(GuiGraphicsExtractor poseStack, float partialTicks, int mouseX, int mouseY) {
        this.bindTexture();
        this.drawTexturedModalRect(poseStack, this.guiLeft, this.guiTop, 0, 0, this.imageWidth, this.imageHeight);
    }

}
