package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.widget.EnumTypeComponent;
import com.denfop.api.widget.ScreenWidget;
import com.denfop.api.widget.WidgetDefault;
import com.denfop.containermenu.ContainerMenuPigFarm;
import net.minecraft.resources.Identifier;

public class ScreenPigFarm<T extends ContainerMenuPigFarm> extends ScreenMain<ContainerMenuPigFarm> {

    public ScreenPigFarm(ContainerMenuPigFarm guiContainer) {
        super(guiContainer);
        this.addComponent(new ScreenWidget(this, 98, 65, EnumTypeComponent.ENERGY_WEIGHT,
                new WidgetDefault<>(this.container.base.energy)
        ));
    }


    @Override
    protected Identifier getTexture() {
        return Identifier.tryBuild(Constants.MOD_ID, "textures/gui/guimachine.png");
    }

}
