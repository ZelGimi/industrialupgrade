package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.blockentity.mechanism.steamboiler.BlockEntitySteamExchangerBoiler;
import com.denfop.containermenu.ContainerMenuDefaultMultiElement;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class ScreenSteamBoilerExchanger<T extends ContainerMenuDefaultMultiElement> extends ScreenMain<ContainerMenuDefaultMultiElement> {

    public ScreenSteamBoilerExchanger(ContainerMenuDefaultMultiElement guiContainer) {
        super(guiContainer);
        this.componentList.clear();

    }

    @Override
    protected void drawGuiContainerBackgroundLayer(GuiGraphicsExtractor poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        super.drawGuiContainerBackgroundLayer(poseStack, partialTicks, mouseX, mouseY);
        bindTexture();
        if (((BlockEntitySteamExchangerBoiler) container.base).isWork()) {
            this.drawTexturedModalRect(poseStack, this.guiLeft + 129, this.guiTop + 13, 243, 1, 12, 64);
        }
    }

    @Override
    protected Identifier getTexture() {
        return Identifier.tryBuild(Constants.MOD_ID, "textures/gui/guisteamboilerexchanger.png");
    }

}
