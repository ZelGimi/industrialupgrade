package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.widget.ScreenWidget;
import com.denfop.api.widget.WidgetDefault;
import com.denfop.client.gui.GuiDraw;
import com.denfop.componets.ComponentButton;
import com.denfop.containermenu.ContainerMenuHeatGraphiteController;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class ScreenHeatGraphiteGraphiteController<T extends ContainerMenuHeatGraphiteController> extends ScreenMain<ContainerMenuHeatGraphiteController> {

    public ScreenHeatGraphiteGraphiteController(ContainerMenuHeatGraphiteController guiContainer) {
        super(guiContainer);
        this.componentList.clear();
        this.imageWidth = 186;
        this.imageHeight = 211;
        this.addComponent(new ScreenWidget(this, 83, 70 - 26, 22, 22,
                new WidgetDefault<>(new ComponentButton(this.container.base, 0) {
                    @Override
                    public String getText() {
                        return "+1";
                    }
                })
        ));
        this.addComponent(new ScreenWidget(this, 83, 70 + 20, 22, 22,
                new WidgetDefault<>(new ComponentButton(this.container.base, 1) {
                    @Override
                    public String getText() {
                        return "-1";
                    }
                })
        ));

        this.addComponent(new ScreenWidget(this, 60, 67, 22, 22,
                new WidgetDefault<>(new ComponentButton(this.container.base, 2) {
                    @Override
                    public String getText() {
                        return "+1";
                    }
                })
        ));
        this.addComponent(new ScreenWidget(this, 106, 67, 22, 22,
                new WidgetDefault<>(new ComponentButton(this.container.base, 3) {
                    @Override
                    public String getText() {
                        return "-1";
                    }
                })
        ));

    }


    @Override
    protected void drawForegroundLayer(GuiGraphicsExtractor poseStack, final int par1, final int par2) {
        super.drawForegroundLayer(poseStack, par1, par2);
        int x = 17;
        int maxWidth = imageWidth - 2 * x;
        int color = ModUtils.convertRGBcolorToInt(15, 125, 205);
        GuiDraw.fittedText(poseStack, font, Localization.translate("reactor.level_graphite")
                + this.container.base.getLevelGraphite(), x, 10, maxWidth, color);
        GuiDraw.fittedText(poseStack, font, Localization.translate("reactor.level_fuel_graphite")
                + ModUtils.getString(this.container.base.getFuelGraphite()), x, 20, maxWidth, color);
        GuiDraw.fittedText(poseStack, font, Localization.translate("reactor.index_graphite")
                + this.container.base.getIndex(), x, 30, maxWidth, color);
    }


    @Override
    protected void drawBackgroundAndTitle(GuiGraphicsExtractor poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        this.bindTexture();
        this.drawTexturedModalRect(poseStack, this.guiLeft, this.guiTop, 0, 0, this.imageWidth, this.imageHeight);
        this.drawTexturedModalRect(poseStack, this.guiLeft + 83, this.guiTop + 67, 188, 3, 23, 23);

        this.drawTexturedModalRect(poseStack, this.guiLeft + 83, this.guiTop + 70 - 26, 188, 43, 22, 22);
        this.drawTexturedModalRect(poseStack, this.guiLeft + 83, this.guiTop + 70 + 20, 211, 43, 22, 22);


        this.drawTexturedModalRect(poseStack, this.guiLeft + 60, this.guiTop + 67, 188, 43, 22, 22);
        this.drawTexturedModalRect(poseStack, this.guiLeft + 106, this.guiTop + 67, 211, 43, 22, 22);

    }

    @Override
    protected Identifier getTexture() {
        return Identifier.tryBuild(Constants.MOD_ID, "textures/gui/guiheat4.png");
    }

}
