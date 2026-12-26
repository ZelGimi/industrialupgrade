package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.upgrades.IUpgradableBlock;
import com.denfop.api.widget.*;
import com.denfop.componets.ComponentSoundButton;
import com.denfop.containermenu.ContainerMenuHydrogenGenerator;
import com.denfop.utils.Localization;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class ScreenHydrogenGenerator<T extends ContainerMenuHydrogenGenerator> extends ScreenMain<ContainerMenuHydrogenGenerator> {

    public ContainerMenuHydrogenGenerator container;
    public String name;

    public ScreenHydrogenGenerator(ContainerMenuHydrogenGenerator container1) {
        super(container1);
        this.container = container1;
        this.name = Localization.translate((container.base).getName());
        this.addWidget(TankWidget.createNormal(this, 70, 20, (container.base).fluidTank));
        this.addComponent(new ScreenWidget(this, 3, 14, EnumTypeComponent.SOUND_BUTTON,
                new WidgetDefault<>(new ComponentSoundButton(this.container.base, 10, this.container.base))
        ));
        this.addComponent(new ScreenWidget(this, 103, 36, EnumTypeComponent.ENERGY_WEIGHT,
                new WidgetDefault<>(this.container.base.energy)
        ));
        this.addComponent(new ScreenWidget(this, 32, 40, EnumTypeComponent.FLUID_PART2,
                new WidgetDefault<>(new EmptyWidget())
        ));
    }


    @Override
    protected Identifier getTexture() {
        return Identifier.tryBuild(Constants.MOD_ID, "textures/gui/guimachine.png");
    }

    protected void drawGuiContainerBackgroundLayer(GuiGraphicsExtractor poseStack, float f, int x, int y) {
        super.drawGuiContainerBackgroundLayer(poseStack, f, x, y);
        if (this.container.base instanceof IUpgradableBlock) {
            bindTexture(Identifier.tryBuild("industrialupgrade", "textures/gui/infobutton.png"));
            this.drawTexturedRect(poseStack, 3.0D, 3.0D, 10.0D, 10.0D, 0.0D, 0.0D);
        }


    }


}
