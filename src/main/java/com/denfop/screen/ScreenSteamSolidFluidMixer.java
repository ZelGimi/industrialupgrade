package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.widget.EnumTypeComponent;
import com.denfop.api.widget.ScreenWidget;
import com.denfop.api.widget.TankWidget;
import com.denfop.api.widget.WidgetDefault;
import com.denfop.componets.ComponentProgress;
import com.denfop.componets.EnumTypeStyle;
import com.denfop.containermenu.ContainerMenuSteamSolidFluidMixer;
import com.denfop.utils.Localization;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ScreenSteamSolidFluidMixer<T extends ContainerMenuSteamSolidFluidMixer> extends ScreenMain<ContainerMenuSteamSolidFluidMixer> {

    public final ContainerMenuSteamSolidFluidMixer container;

    public ScreenSteamSolidFluidMixer(ContainerMenuSteamSolidFluidMixer container1) {
        super(container1, EnumTypeStyle.STEAM);
        this.container = container1;

        this.addWidget(TankWidget.createNormal(this, 34, 21, container.base.fluidTank1));
        this.addWidget(TankWidget.createNormal(this, 66 + 45, 21, container.base.fluidTank2));
        this.addWidget(TankWidget.createNormal(this, 66 + 75, 21, container.base.fluidTank3));
        this.addComponent(new ScreenWidget(this, 7, 64, EnumTypeComponent.STEAM_FLUID,
                new WidgetDefault<>(this.container.base.steam)
        ));
        this.addComponent(new ScreenWidget(this, 10, 54, EnumTypeComponent.NULL,
                new WidgetDefault<>(this.container.base.pressure)
        ));
        this.addComponent(new ScreenWidget(this, 85, 45, EnumTypeComponent.STEAM_PROCESS,
                new WidgetDefault<>(new ComponentProgress(this.container.base, 1,
                        (short) 0
                ) {
                    @Override
                    public double getBar() {
                        return container.base.getProgress();
                    }
                })
        ));
    }

    private void handleUpgradeTooltip(int mouseX, int mouseY) {
        if (mouseX >= 3 && mouseX < 13 && mouseY >= 3 && mouseY < 13) {
            List<String> text = new ArrayList<>();
            text.add(Localization.translate("steam_machine.info"));
            List<String> compatibleUpgrades = new ArrayList<>();
            for (int i = 1; i < 11; i++) {
                compatibleUpgrades.add(Localization.translate("steam_machine.info" + i));
            }
            Iterator<String> var5 = compatibleUpgrades.iterator();
            String itemstack;
            while (var5.hasNext()) {
                itemstack = var5.next();
                text.add(itemstack);
            }

            this.drawTooltip(mouseX - 60, mouseY, text);
        }
    }

    protected void drawForegroundLayer(GuiGraphicsExtractor poseStack, int par1, int par2) {
        super.drawForegroundLayer(poseStack, par1, par2);
        handleUpgradeTooltip(par1, par2);

    }

    protected void drawBackgroundAndTitle(GuiGraphicsExtractor poseStack, float partialTicks, int mouseX, int mouseY) {
        this.bindTexture();
        this.drawTexturedModalRect(poseStack, this.guiLeft, this.guiTop, 0, 0, this.imageWidth, this.imageHeight);
    }

    protected void drawGuiContainerBackgroundLayer(GuiGraphicsExtractor poseStack, float f, int x, int y) {
        super.drawGuiContainerBackgroundLayer(poseStack, f, x, y);
        bindTexture(getTexture());
        String name = Localization.translate(this.container.base.getName());
        this.drawXCenteredString(poseStack, this.imageWidth / 2 + 15, 5, name, 4210752, false);
        bindTexture(Identifier.tryBuild("industrialupgrade", "textures/gui/infobutton.png"));
        this.drawTexturedRect(poseStack, 3.0D, 3.0D, 10.0D, 10.0D, 0.0D, 0.0D);

    }


    public Identifier getTexture() {
        return Identifier.tryBuild(Constants.TEXTURES, "textures/gui/guisteam_machine.png");
    }

}
