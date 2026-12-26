package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.containermenu.ContainerMenuCyclotronElectrostaticDeflector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class ScreenCyclotronElectrostaticDeflector<T extends ContainerMenuCyclotronElectrostaticDeflector> extends ScreenMain<ContainerMenuCyclotronElectrostaticDeflector> {

    public ScreenCyclotronElectrostaticDeflector(ContainerMenuCyclotronElectrostaticDeflector guiContainer) {
        super(guiContainer);
        this.componentList.clear();
    }

    @Override
    protected Identifier getTexture() {
        return Identifier.tryBuild(Constants.MOD_ID, "textures/gui/guicyclotron2.png");
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(GuiGraphicsExtractor poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        super.drawGuiContainerBackgroundLayer(poseStack, partialTicks, mouseX, mouseY);

        this.bindTexture();
        this.drawTexturedModalRect(poseStack, this.guiLeft + 80, this.guiTop + 44, 237, 1, 18, 18);
    }

}
