package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.containermenu.ContainerMenuLeadBox;
import com.denfop.utils.Localization;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public class ScreenLeadBox<T extends ContainerMenuLeadBox> extends ScreenMain<ContainerMenuLeadBox> {

    private static final Identifier background = Identifier.tryBuild(Constants.TEXTURES, "textures/gui/guileadbox.png");
    private final String name;

    public ScreenLeadBox(ContainerMenuLeadBox container, final ItemStack itemStack1) {
        super(container);

        this.name = Localization.translate(itemStack1.getItem().getDescriptionId());
        this.componentList.clear();
    }


    protected void drawForegroundLayer(GuiGraphicsExtractor poseStack, int par1, int par2) {
        super.drawForegroundLayer(poseStack, par1, par2);
        draw(poseStack, this.name, (this.imageWidth - getStringWidth(this.name)) / 2 - 10, 5, 0);
    }

    protected void drawBackgroundAndTitle(GuiGraphicsExtractor poseStack, float partialTicks, int mouseX, int mouseY) {
        this.bindTexture();
        this.drawTexturedModalRect(poseStack, this.guiLeft(), this.guiTop(), 0, 0, this.imageWidth, this.imageHeight);
        int slots = this.menu.inventorySize;

    }

    protected Identifier getTexture() {
        return background;
    }

}
