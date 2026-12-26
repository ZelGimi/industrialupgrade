package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.widget.EnumTypeComponent;
import com.denfop.api.widget.FluidDefaultWidget;
import com.denfop.api.widget.ScreenWidget;
import com.denfop.api.widget.WidgetDefault;
import com.denfop.blockentity.geothermalpump.BlockEntityGeothermalGenerator;
import com.denfop.containermenu.ContainerMenuGeothermalgenerator;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

import static com.denfop.api.widget.TankWidget.getSafeFluidSprite;

public class ScreenGeothermalGenerator<T extends ContainerMenuGeothermalgenerator> extends ScreenMain<ContainerMenuGeothermalgenerator> {
    public ScreenGeothermalGenerator(ContainerMenuGeothermalgenerator guiContainer) {
        super(guiContainer);
        this.componentList.clear();
        this.addComponent(new ScreenWidget(this, 110,(this.imageHeight - 80) / 2, EnumTypeComponent.QUANTUM_ENERGY_WEIGHT,
                new WidgetDefault<>(this.container.base.getEnergy())
        ));
        this.addWidget((new FluidDefaultWidget(this, this.imageWidth / 2 - 10, 20,
                ((BlockEntityGeothermalGenerator) guiContainer.base).getFluidTank().getFluid()
        ) {
            @Override
            public void drawBackground(GuiGraphics poseStack, final int mouseX, final int mouseY) {
                bindCommonTexture();
                FluidStack fs = ((BlockEntityGeothermalGenerator) guiContainer.base).getFluidTank().getFluid();
                if (!fs.isEmpty() && fs.getAmount() > 0) {
                    int fluidX = this.x + 1;
                    int fluidY = this.y + 1;
                    int fluidWidth = 10;
                    int fluidHeight = 45;
                    Fluid fluid = fs.getFluid();
                    IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid);
                    TextureAtlasSprite sprite = getSafeFluidSprite(fs);
                    int color = extensions.getTintColor();
                    bindBlockTexture();
                    this.gui.drawSprite(poseStack,
                            mouseX + fluidX,
                            mouseY + fluidY + (45 - fluidHeight * (fs.getAmount() / 10000D)),
                            fluidWidth,
                            fluidHeight * (fs.getAmount() / 10000D),
                            sprite,
                            color,
                            1.0,
                            false,
                            false
                    );
                }
                bindTexture(commonTexture1);
            }

            @Override
            public void drawForeground(GuiGraphics poseStack, final int mouseX, final int mouseY) {
                if (mouseX >= this.x - 4 && mouseX <= this.x + 15 && mouseY >= this.y - 4 && mouseY <= this.y
                        + 51) {
                    List<String> lines = this.getToolTip();
                    if (this.getTooltipProvider() != null) {
                        String tooltip = this.getTooltipProvider().get();
                        if (tooltip != null && !tooltip.isEmpty()) {
                            addLines(lines, tooltip);
                        }
                    }

                    if (!lines.isEmpty()) {
                        this.gui.drawTooltip(mouseX, mouseY, lines);
                    }
                }
            }
        }));
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(GuiGraphics poseStack, final float partialTicks, final int mouseX,
            final int mouseY) {
        super.drawGuiContainerBackgroundLayer(poseStack, partialTicks, mouseX, mouseY);
        bindTexture();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        drawTexturedModalRect(poseStack, this.guiLeft + this.imageWidth / 2 - 10 - 4, guiTop + 20 - 4, 235,
                98, 20, 55
        );
        for (final ScreenWidget element : this.elements) {
            element.drawBackground(poseStack, guiLeft, guiTop);
        }
    }

    @Override
    protected ResourceLocation getTexture() {
        return ResourceLocation.tryBuild(Constants.MOD_ID, "textures/gui/guigeothermalpump.png");
    }
}
