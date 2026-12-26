package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.widget.TankWidget;
import com.denfop.componets.Fluids;
import com.denfop.containermenu.ContainerMenuSmelteryFuelTank;
import com.denfop.utils.Keyboard;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

public class ScreenSmelteryFuelTank<T extends ContainerMenuSmelteryFuelTank> extends ScreenMain<ContainerMenuSmelteryFuelTank> {
    public ScreenSmelteryFuelTank(ContainerMenuSmelteryFuelTank guiContainer) {
        super(guiContainer);
        this.componentList.clear();

        this.addWidget(new TankWidget(this, 67, 15, 37, 49, container.base.getFuelTank()) {
            protected List<String> getToolTip() {
                List<String> ret = new ArrayList<>();
                FluidStack fs = container.base.getFuelTank().getFluid();
                boolean canViewFluids = this.tank instanceof Fluids.InternalFluidTank availableTank
                        && !availableTank.getFluidList().isEmpty();
                boolean showFluids = canViewFluids && Keyboard.isKeyDown(Keyboard.KEY_LSHIFT);
                if (showFluids) {
                    if (this.tank instanceof Fluids.InternalFluidTank) {
                        Fluids.InternalFluidTank tank1 = (Fluids.InternalFluidTank) this.tank;
                        ret.add(Localization.translate("iu.tank.fluids"));
                        ret.addAll(tank1.getFluidList());
                    }
                } else if (!fs.isEmpty() && fs.getAmount() > 0) {
                    Fluid fluid = fs.getFluid();
                    if (fluid != null) {
                        ret.add(Localization.translate(fluid.getFluidType().getDescriptionId()) + ": " + fs.getAmount()
                                + " " + Localization.translate("iu.generic.text.mb"));
                    } else {
                        ret.add(Localization.translate("iu.tooltip.fluid.invalid"));
                    }
                } else {
                    ret.add(Localization.translate("iu.generic.text.empty"));
                }

                if (canViewFluids && !showFluids) {
                    ret.add(Localization.translate("iu.tank.fluids.shift"));
                }
                return ret;
            }

            @Override
            public void drawBackground(GuiGraphics poseStack, final int mouseX, final int mouseY) {
                FluidStack fs = this.tank.getFluid();
                if (!fs.isEmpty() && fs.getAmount() > 0) {
                    int fluidX = this.x;
                    int fluidY = this.y;
                    int fluidWidth;
                    int fluidHeight;
                    fluidX += 3;
                    fluidY += 3;
                    fluidWidth = 37;
                    fluidHeight = 50;

                    Fluid fluid = fs.getFluid();
                    IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid);
                    TextureAtlasSprite sprite = getSafeFluidSprite(fs);
                    int color = extensions.getTintColor();
                    double renderHeight = (double) fluidHeight * ModUtils.limit(
                            (double) fs.getAmount() / (double) this.tank.getCapacity(),
                            0.0D,
                            1.0D
                    );
                    bindBlockTexture();
                    this.gui.drawSprite(poseStack,
                            mouseX + fluidX,
                            mouseY + (double)(fluidY + fluidHeight) - renderHeight,
                            fluidWidth,
                            renderHeight,
                            sprite,
                            color,
                            1.0D,
                            false,
                            true
                    );
                    this.gui.bindTexture();
                    this.gui.drawTexturedModalRect(poseStack, this.gui.guiLeft + 95, this.gui.guiTop + 21,
                            177, 1, 19, 46);
                }
            }
        });
    }

    @Override
    protected void drawBackgroundAndTitle(GuiGraphics poseStack, final float partialTicks, final int mouseX,
            final int mouseY) {
        this.bindTexture();
        this.drawTexturedModalRect(poseStack, this.guiLeft, this.guiTop, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void drawForegroundLayer(GuiGraphics poseStack, final int par1, final int par2) {
        super.drawForegroundLayer(poseStack, par1, par2);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(GuiGraphics poseStack, final float partialTicks, final int mouseX,
            final int mouseY) {
        super.drawGuiContainerBackgroundLayer(poseStack, partialTicks, mouseX, mouseY);
    }

    @Override
    protected ResourceLocation getTexture() {
        return ResourceLocation.tryBuild(Constants.MOD_ID, "textures/gui/guismeltery_fuel.png");
    }
}
