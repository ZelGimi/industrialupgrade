package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.containermenu.ContainerMenuCyclotronChamber;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class ScreenCyclotronChamber<T extends ContainerMenuCyclotronChamber> extends ScreenMain<ContainerMenuCyclotronChamber> {

    public ScreenCyclotronChamber(ContainerMenuCyclotronChamber guiContainer) {
        super(guiContainer);
        this.componentList.clear();
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(GuiGraphicsExtractor poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        super.drawGuiContainerBackgroundLayer(poseStack, partialTicks, mouseX, mouseY);
        this.bindTexture();
        this.drawTexturedModalRect(poseStack, this.guiLeft + 80, this.guiTop + 44, 237, 1, 18, 18);
    }

    @Override
    protected Identifier getTexture() {
        return Identifier.tryBuild(Constants.MOD_ID, "textures/gui/guicyclotron2.png");
    }

}
