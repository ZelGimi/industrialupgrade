package com.denfop.api.widget;

import com.denfop.screen.ScreenIndustrialUpgrade;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class SpaceMainGreenInterfaceWidget extends ScreenWidget {


    public SpaceMainGreenInterfaceWidget(ScreenIndustrialUpgrade<?> gui, int x, int y, int width, int height) {
        super(gui, x, y, width, height);
    }

    public void drawBackground(GuiGraphicsExtractor poseStack, int mouseX, int mouseY) {
        mouseX = gui.guiLeft();
        mouseY = gui.guiTop();
        ScreenIndustrialUpgrade.bindTexture(Identifier.tryBuild("industrialupgrade", "textures/gui/gui_space_main_green.png"));
        gui.drawTexturedModalRect(poseStack, mouseX + this.x, mouseY + this.y, 0, 0, width - 5, height - 5);
        gui.drawTexturedModalRect(poseStack, mouseX + this.x + width - 6, mouseY + this.y, 251, 0, 5, height - 5);
        gui.drawTexturedModalRect(poseStack, mouseX + this.x, mouseY + this.y - 6 + this.height, 0, 250, width - 3, 6);
        gui.drawTexturedModalRect(poseStack, mouseX + this.x + width - 7, mouseY + this.y - 6 + this.height, 250, 250, 6, 6);

        gui.bindTexture();
    }

}
