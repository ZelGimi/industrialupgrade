package com.denfop.screen;


import net.minecraft.client.input.MouseButtonEvent;
import com.denfop.Constants;
import com.denfop.api.widget.*;
import com.denfop.blockentity.base.BlockEntityMultiMatter;
import com.denfop.componets.ComponentButton;
import com.denfop.componets.ComponentSoundButton;
import com.denfop.containermenu.ContainerMenuMultiMatter;
import com.denfop.utils.Localization;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;


public class ScreenMultiMatter<T extends ContainerMenuMultiMatter> extends ScreenMain<ContainerMenuMultiMatter> {

    public final ContainerMenuMultiMatter container;
    public final String progressLabel;
    public final String amplifierLabel;

    public ScreenMultiMatter(ContainerMenuMultiMatter container1) {
        super(container1, container1.base.getStyle());
        this.container = container1;
        this.progressLabel = Localization.translate("Matter.gui.info.progress");
        this.amplifierLabel = Localization.translate("Matter.gui.info.amplifier");

        this.addComponent(new ScreenWidget(this, 4, 15, EnumTypeComponent.SOUND_BUTTON,
                new WidgetDefault<>(new ComponentSoundButton(this.container.base, 10, this.container.base))
        ));

        this.componentList.add(new ScreenWidget(this, 117, 41, EnumTypeComponent.FLUID_PART,
                new WidgetDefault<>(new EmptyWidget())
        ));
        this.componentList.add(new ScreenWidget(this, 45, 60, EnumTypeComponent.WORK_BUTTON,
                new WidgetDefault<>(new ComponentButton(this.container.base, 0, "") {
                    @Override
                    public String getText() {
                        return ((BlockEntityMultiMatter) this.getEntityBlock()).work ? Localization.translate("turn_off") :
                                Localization.translate("turn_on");
                    }

                    @Override
                    public boolean active() {
                        return !((BlockEntityMultiMatter) this.getEntityBlock()).work;
                    }
                })
        ));
    }

    protected void onIndustrialClick(MouseButtonEvent mouseEvent, boolean doubleClick) {
        int i = (int) mouseEvent.x();
        int j = (int) mouseEvent.y();
        super.onIndustrialClick(mouseEvent, doubleClick);
        int xMin = (this.width - this.getXSize()) / 2;
        int yMin = (this.height - this.getYSize()) / 2;
        int x = i - xMin;
        int y = j - yMin;

    }

    protected void drawForegroundLayer(GuiGraphicsExtractor poseStack, int par1, int par2) {
        super.drawForegroundLayer(poseStack, par1, par2);
        TankWidget.createNormal(this, 96, 22, container.base.fluidTank).drawForeground(poseStack, par1, par2);
        draw(poseStack, this.progressLabel, 8, 29, 4210752);
        draw(poseStack, this.container.base.getProgressAsString(), 18, 39, 4210752);
        if ((this.container.base).scrap > 0) {
            draw(poseStack, this.amplifierLabel, 8, 49, 4210752);
            draw(poseStack, "" + (this.container.base).scrap, 8, 59, 4210752);
        }
        this.drawForeground(poseStack, par1, par2);

    }

    @Override
    protected void renderBg(GuiGraphicsExtractor poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        super.renderBg(poseStack, partialTicks, mouseX, mouseY);
        TankWidget.createNormal(this, 96, 22, container.base.fluidTank).drawBackground(poseStack, this.guiLeft(), guiTop());
    }

    protected void drawBackgroundAndTitle(GuiGraphicsExtractor poseStack, float partialTicks, int mouseX, int mouseY) {
        this.bindTexture();
        this.drawTexturedModalRect(poseStack, this.guiLeft(), this.guiTop(), 0, 0, this.getXSize(), this.getYSize());
        String name = Localization.translate(this.container.base.getName());
        int textWidth = this.getStringWidth(name);
        float scale = 1.0f;


        if (textWidth > 120) {
            scale = 120f / textWidth;
        }

        org.joml.Matrix3x2fStack pose = poseStack.pose();
        pose.pushMatrix();
        pose.scale(scale, scale);


        int centerX = this.guiLeft() + this.getXSize() / 2;
        int textX = (int) ((centerX / scale) - (textWidth / 2.0f));
        int textY = (int) ((this.guiTop() + 6) / scale);


        draw(poseStack, name, textX, textY, 4210752);


        pose.popMatrix();
    }

    public Identifier getTexture() {

        return Identifier.tryBuild(Constants.MOD_ID, "textures/gui/guimachine.png");


    }

}
