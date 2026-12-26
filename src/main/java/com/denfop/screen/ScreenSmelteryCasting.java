package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.widget.AdvancedTooltipWidget;
import com.denfop.api.widget.FluidDefaultWidget;
import com.denfop.blockentity.smeltery.BlockEntitySmelteryController;
import com.denfop.containermenu.ContainerMenuSmelteryCasting;
import com.denfop.utils.ModUtils;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class ScreenSmelteryCasting<T extends ContainerMenuSmelteryCasting> extends ScreenMain<ContainerMenuSmelteryCasting> {

    public ScreenSmelteryCasting(ContainerMenuSmelteryCasting guiContainer) {
        super(guiContainer);
        this.componentList.clear();

    }

    @Override
    protected void drawForegroundLayer(GuiGraphicsExtractor poseStack, final int par1, final int par2) {
        super.drawForegroundLayer(poseStack, par1, par2);
        new AdvancedTooltipWidget(this, 69, 34, 100, 52)
                .withTooltip(ModUtils.getString(this.getContainer().base.progress.getBar() * 100) + "%")
                .drawForeground(poseStack, par1, par2);
        if (container.base.getMain() != null) {
            BlockEntitySmelteryController controller = (BlockEntitySmelteryController) container.base.getMain();
            if (controller.getFirstTank() != null) {
                new FluidDefaultWidget(this, 49, 34, controller.getFirstTank().getFluid()).drawForeground(poseStack, par1, par2);
            }
        }
    }

    @Override
    protected void drawBackgroundAndTitle(GuiGraphicsExtractor poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        this.bindTexture();
        this.drawTexturedModalRect(poseStack, this.guiLeft, this.guiTop, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(GuiGraphicsExtractor poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        super.drawGuiContainerBackgroundLayer(poseStack, partialTicks, mouseX, mouseY);
        this.bindTexture();
        drawTexturedModalRect(poseStack,
                this.guiLeft + 69,
                guiTop + 34,
                177,
                1,
                (int) (this.getContainer().base.progress.getBar() * 32),
                20
        );
        if (container.base.getMain() != null) {
            BlockEntitySmelteryController controller = (BlockEntitySmelteryController) container.base.getMain();
            if (controller.getFirstTank() != null) {
                new FluidDefaultWidget(this, 49, 34, controller.getFirstTank().getFluid()).drawBackground(poseStack,
                        this.guiLeft,
                        guiTop
                );
            }
        }
    }

    @Override
    protected Identifier getTexture() {
        return Identifier.tryBuild(Constants.MOD_ID, "textures/gui/guismeltery_casting.png");
    }

}
