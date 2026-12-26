package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.widget.TooltipWidget;
import com.denfop.containermenu.ContainerMenuSolarGeneratorEnergy;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;


public class ScreenSolarGeneratorEnergy<T extends ContainerMenuSolarGeneratorEnergy> extends ScreenMain<ContainerMenuSolarGeneratorEnergy> {

    private static final Identifier background = Identifier.tryBuild(
            Constants.MOD_ID,
            "textures/gui/SunnariumGenerator.png".toLowerCase()
    );
    private final ContainerMenuSolarGeneratorEnergy container;
    private final String name;

    public ScreenSolarGeneratorEnergy(ContainerMenuSolarGeneratorEnergy container1) {
        super(container1, container1.base.getStyle());
        componentList.clear();


        this.container = container1;
        this.name = Localization.translate(container1.base.getName());


    }

    @Override
    protected void drawBackgroundAndTitle(GuiGraphicsExtractor poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        this.bindTexture();
        this.drawTexturedModalRect(poseStack, this.guiLeft(), this.guiTop(), 0, 0, this.imageWidth, this.imageHeight);
        String name = Localization.translate(this.container.base.getName());
        int textWidth = this.getStringWidth(name);
        float scale = 1.0f;


        if (textWidth > 120) {
            scale = 120f / textWidth;
        }

        org.joml.Matrix3x2fStack pose = poseStack.pose();
        pose.pushMatrix();
        pose.scale(scale, scale);


        int centerX = this.guiLeft() + this.imageWidth / 2;
        int textX = (int) ((centerX / scale) - (textWidth / 2.0f));
        int textY = (int) ((this.guiTop() + 6) / scale);


        draw(poseStack, name, textX, textY, 4210752);


        pose.popMatrix();
    }

    @Override
    protected void drawForegroundLayer(GuiGraphicsExtractor poseStack, final int mouseX, final int mouseY) {
        super.drawForegroundLayer(poseStack, mouseX, mouseY);
        queueSolarUpgradeTooltip(mouseX, mouseY);
        String tooltip = "SE: " + ModUtils.getString(this.container.base.sunenergy.getEnergy());
        new TooltipWidget(this, 66, 33, 53, 10).withTooltip(tooltip).drawForeground(poseStack, mouseX, mouseY);
        draw(poseStack, Localization.translate("gui.SuperSolarPanel.generating") +
                        ": " + (int) this.container.base.generation + Localization.translate("iu.machines_work_energy_type_se"),
                29, 61, ModUtils.convertRGBcolorToInt(13, 229, 34)
        );
    }

    protected void drawGuiContainerBackgroundLayer(GuiGraphicsExtractor poseStack, float f, int x, int y) {

        bindTexture(background);

        int j = guiLeft();
        int k = guiTop();

        this.drawBackground(poseStack);
        bindTexture(background);

        if (this.container.base.sunenergy.getEnergy() > 0.0D) {
            int i1 = (int) (52.0D * this.container.base.sunenergy.getFillRatio());
            drawTexturedModalRect(poseStack, j + 66, k + 33, 179, 3, i1 + 1, 10);
        }


        bindTexture(Identifier.tryBuild(Constants.MOD_ID, "textures/gui/infobutton.png"));
        drawTexturedModalRect(poseStack, j + 3, k + 3, 0, 0, 10, 10);
    }

    @Override
    protected Identifier getTexture() {
        return background;
    }

}
