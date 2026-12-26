package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.space.IBaseResource;
import com.denfop.api.space.IBody;
import com.denfop.api.space.fakebody.Data;
import com.denfop.api.widget.ScrollDirection;
import com.denfop.api.widget.TooltipWidget;
import com.denfop.sound.EnumSound;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

import static com.denfop.api.widget.ScreenWidget.bindBlockTexture;
import static com.denfop.api.widget.TankWidget.getSafeFluidSprite;
import static com.denfop.screen.ScreenIndustrialUpgrade.bindTexture;

public class ScreenResourceBody extends ScreenDefaultResearchTable {
    boolean hoverDelete;

    public ScreenResourceBody(ScreenResearchTableSpace tileEntityResearchTableSpace) {
        super(tileEntityResearchTableSpace, 25, 25, 150, 150);
    }

    @Override
    public void drawForegroundLayer(GuiGraphics poseStack, int par1, int par2) {
        super.drawForegroundLayer(poseStack, par1, par2);
        IBody planet = this.getTile().focusedPlanet;
        double data = getTile().getContainer().base.getResearchPercent(planet);
        for (int i = 0; i < planet.getResources().size(); i++) {
            IBaseResource resource = planet.getResources().get(i);
            if (resource.getItemStack() != null) {
                new TooltipWidget(getTile(), this.x + offsetX1 + ((15 + (i % 7) * 18)), this.y + offsetY1 + (int)((27
                        + 18 * (i / 7))), 18, 18).withTooltip(
                        (!(resource.getPercentPanel() > data) ? resource
                        .getItemStack()
                                .getHoverName().getString() : "???") + "\n" + Localization.translate("iu.space_chance")
                        + " " + ModUtils.getString(
                                resource.getChance() * 100D / resource.getMaxChance()) + "%" +
                                "\n" + Localization.translate("iu.space_rover") + " " + Localization.translate("iu"
                        +
                                ".space_rover_" + resource.getTypeRovers().name().toLowerCase())
                ).drawForeground(poseStack, par1, par2);
            }
            if (resource.getFluidStack() != null && !(resource.getPercentPanel() > data)) {
                new TooltipWidget(getTile(), this.x + offsetX1 + ((15 + (i % 7) * 18)),(int) this.y + offsetY1
                        + ((27 + 18 * (i / 7))), 16, 16).withTooltip(
                        (!(resource.getPercentPanel() > data) ? resource
                        .getFluidStack()
                                .getHoverName().getString() : "???") + "\n" + (!(resource.getPercentPanel() > data)
                        ? Localization.translate("iu.space_amount") : "??? mb") + " " + resource.getFluidStack().getAmount()
                        + "mb" + "\n" +
                                Localization.translate("iu.space_chance") + " " + ModUtils.getString(resource.getChance() * 100D / resource
                        .getMaxChance()) + "%" +
                                "\n" + Localization.translate("iu.space_rover") + " " + Localization.translate("iu.space_rover_"
                        + resource
                                .getTypeRovers()
                                .name()
                                .toLowerCase())
                ).drawForeground(poseStack, par1, par2);
            }
        }
        hoverDelete = false;
        if (par1 >= this.x + offsetX1 + width - 20 && par2 <= this.x + offsetX1 + width - 20 + 15 && par2 >= this.y
                + offsetY1 + 5 && par2 <= this.y + offsetY1 + 20) {
            hoverDelete = true;
        }
    }

    @Override
    public void drawGuiContainerBackgroundLayer(GuiGraphics poseStack, float partialTicks, int mouseX, int mouseY) {
        super.drawGuiContainerBackgroundLayer(poseStack, partialTicks, mouseX, mouseY);
        this.getTile().drawString(poseStack, Localization.translate("iu.space.planet.resource"), getTile().guiLeft
                + this.x + offsetX1 + width / 2 - tile.getStringWidth(Localization.translate("iu.space.planet.resource")) / 2,
                getTile().guiTop + this.y + offsetY1 + 5, ModUtils.convertRGBAcolorToInt(255, 255, 255));
        IBody planet = this.getTile().focusedPlanet;
        PoseStack pose = poseStack.pose();
        int guiLeft = getTile().guiLeft + this.x + offsetX1;
        int guiTop = getTile().guiTop + this.y + offsetY1;
        pose.pushPose();
        pose.translate(guiLeft + width - 20, guiTop + 5, 20);
        bindTexture(ResourceLocation.tryBuild(Constants.MOD_ID, "textures/gui/gui_space_other.png"));
        pose.scale(0.5f, 0.5f, 1);
        if (!hoverDelete)
            getTile().drawTexturedModalRect(poseStack, 0, 0, 139, 32, 30, 30);
        else
            getTile().drawTexturedModalRect(poseStack, 0, 0, 170, 32, 30, 30);
        pose.popPose();
        double data = getTile().getContainer().base.getResearchPercent(planet);
        for (int i = 0; i < planet.getResources().size(); i++) {
            IBaseResource baseResource = planet.getResources().get(i);
            if (baseResource.getPercentPanel() > data) {
            }
            if (baseResource.getItemStack() != null || baseResource.getFluidStack() != null) {
                if (baseResource.getPercentPanel() <= data && baseResource.getItemStack() != null) {
                    RenderSystem.enableBlend();
                    pose.translate(0, 0, -100);
                    poseStack.renderItem(baseResource.getItemStack(),((15 + (i % 7) * 18)) + guiLeft,(int)((27
                            + 18 * (i / 7))) + guiTop);
                    poseStack.renderItemDecorations(Minecraft.getInstance().font, baseResource.getItemStack(),
                            ((15 + (i % 7) * 18)) + guiLeft,(int)((27 + 18 * (i / 7))) + guiTop);
                    pose.translate(0, 0, 100);
                    RenderSystem.disableBlend();
                } else if (baseResource.getPercentPanel() <= data && baseResource.getFluidStack() != null) {
                    int fluidX = ((15 + (i % 7) * 18)) + 1;
                    int fluidY = ((27 + 18 * (i / 7))) + 1;
                    int fluidWidth = 16;
                    int fluidHeight = 16;
                    Fluid fluid = baseResource.getFluidStack().getFluid();
                    IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid);
                    TextureAtlasSprite sprite = getSafeFluidSprite(baseResource.getFluidStack());
                    int color = extensions.getTintColor();
                    bindBlockTexture();
                    this.getTile().drawSprite(poseStack,
                            guiLeft + fluidX,
                            guiTop + fluidY,
                            fluidWidth,
                            fluidHeight,
                            sprite,
                            color,
                            1.0,
                            false,
                            false
                    );
                } else {
                    ItemStack stack = new ItemStack(Items.BARRIER);

                    RenderSystem.enableBlend();
                    poseStack.renderItem(stack,((15 + (i % 7) * 18)) + guiLeft,(int)((27 + 18 * (i / 7))) + guiTop);
                    poseStack.renderItemDecorations(Minecraft.getInstance().font, stack,((15 + (i % 7) * 18))
                            + guiLeft,(int)((27 + 18 * (i / 7))) + guiTop);
                    RenderSystem.disableBlend();
                }
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, ScrollDirection direction) {
        return super.mouseScrolled(mouseX, mouseY, direction);
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY) {
        if (hoverDelete) {
            this.getTile().defaultResearchGuis.remove(this);
            getTile().getContainer().player.playSound(EnumSound.button.getSoundEvent(), 0.5F, 1);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY);
    }
}
