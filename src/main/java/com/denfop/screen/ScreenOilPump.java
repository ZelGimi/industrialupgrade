package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.vein.common.Type;
import com.denfop.api.widget.*;
import com.denfop.containermenu.ContainerMenuOilPump;
import com.denfop.utils.Localization;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ScreenOilPump<T extends ContainerMenuOilPump> extends ScreenMain<ContainerMenuOilPump> {
    public final ContainerMenuOilPump container;

    public ScreenOilPump(ContainerMenuOilPump container1) {
        super(container1);
        this.container = container1;
        addWidget(TankWidget.createNormal(this, 96, 22, container.base.fluidTank));
        this.componentList.add(new ScreenWidget(this, 117, 41, EnumTypeComponent.FLUID_PART,
                new WidgetDefault<>(new EmptyWidget())
        ));
        this.componentList.add(new ScreenWidget(this, 43, 39, EnumTypeComponent.OIL,
                new WidgetDefault<>(new EmptyWidget()) {
                    @Override
                    public void drawBackground(GuiGraphics graphics, int guiX, int guiY, ScreenWidget widget) {
                        if (!hasOilField())
                    return;
                        EnumTypeComponent type = widget.getType();
                        double ratio = Math.max(0.0D, Math.min(1.0D,
                                container.base.count / (double) container.base.maxcount));
                        int filled = (int) Math.ceil(ratio * type.getHeight());
                        if (filled <= 0)
                    return;
                        widget.getGui().drawTexturedModalRect(graphics,
                                guiX + widget.getX() + type.getEndX(),
                                guiY + widget.getY() + type.getEndY() + type.getHeight() - filled,
                                type.getX1(), type.getY1() + type.getHeight() - filled,
                                type.getWeight(), filled);
            }

                    @Override
                    public String getText(final ScreenWidget screenWidget) {
                        if (!hasOilField())
                    return Localization.translate("iu.notfindoil");
                        return Localization.oilName(container.base.vein.getMeta()) + " "
                                + Math.max(0, container.base.count) + " mB / "
                                + container.base.maxcount + " mB";
            }
        }
        ));
    }

    private boolean hasOilField() {
        return container.base.vein != null && container.base.find
                && container.base.maxcount > 0 && container.base.type == Type.OIL.ordinal();
    }

    public ResourceLocation getTexture() {
        return new ResourceLocation(Constants.MOD_ID, "textures/gui/guimachine.png");
    }
}
