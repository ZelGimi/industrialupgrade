package com.denfop.api.widget;

import com.denfop.screen.ScreenIndustrialUpgrade;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class ResearchTableInterfaceWidget extends ScreenWidget {


    public ResearchTableInterfaceWidget(ScreenIndustrialUpgrade<?> gui, int x, int y, int width, int height) {
        super(gui, x, y, width, height);
    }

    public void drawBackground(GuiGraphicsExtractor poseStack, int mouseX, int mouseY) {
        mouseX = gui.guiLeft();
        mouseY = gui.guiTop();
        ScreenIndustrialUpgrade.bindTexture(Identifier.tryBuild("industrialupgrade", "textures/gui/guiresearch_table.png"));
        gui.drawTexturedModalRect(poseStack, mouseX + this.x, mouseY + this.y, 0, 0, width - 5, height - 5);
        gui.drawTexturedModalRect(poseStack, mouseX + this.x + width - 6, mouseY + this.y, 251, 0, 6, height - 5);
        gui.drawTexturedModalRect(poseStack, mouseX + this.x, mouseY + this.y - 6 + this.height, 0, 250, width - 3, 6);
        gui.drawTexturedModalRect(poseStack, mouseX + this.x + width - 7, mouseY + this.y - 6 + this.height, 250, 250, 7, 5);

        gui.bindTexture();
    }

}
