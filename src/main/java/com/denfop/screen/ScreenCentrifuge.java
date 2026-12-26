package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.widget.EnumTypeComponent;
import com.denfop.api.widget.ScreenWidget;
import com.denfop.api.widget.WidgetDefault;
import com.denfop.containermenu.ContainerMenuCentrifuge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class ScreenCentrifuge<T extends ContainerMenuCentrifuge> extends ScreenMain<ContainerMenuCentrifuge> {

    public ScreenCentrifuge(ContainerMenuCentrifuge guiContainer) {
        super(guiContainer);
        this.addComponent(new ScreenWidget(this, 130, 55, EnumTypeComponent.ENERGY,
                new WidgetDefault<>(this.container.base.energy)
        ));
        this.addComponent(new ScreenWidget(this, 71, 34, EnumTypeComponent.PROCESS,
                new WidgetDefault<>(this.container.base.componentProgress)
        ));
    }

    @Override
    protected void drawForegroundLayer(GuiGraphicsExtractor poseStack, final int par1, final int par2) {
        super.drawForegroundLayer(poseStack, par1, par2);
        poseStack.text(Minecraft.getInstance().font, "RPM: " + this.container.base.rpm,
                68, 65,
                0xFF000000, false
        );

    }

    @Override
    protected Identifier getTexture() {
        return Identifier.tryBuild(Constants.MOD_ID, "textures/gui/guimachine.png");
    }

}
