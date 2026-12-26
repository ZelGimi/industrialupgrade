package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.energy.networking.EnergyNetGlobal;
import com.denfop.api.widget.TooltipWidget;
import com.denfop.containermenu.ContainerMenuElectricBlock;
import com.denfop.utils.ListInformationUtils;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ScreenElectricBlock<T extends ContainerMenuElectricBlock> extends ScreenMain<ContainerMenuElectricBlock> {

    private static final Identifier background = Identifier.tryBuild(
            Constants.MOD_ID,
            "textures/gui/GUIElectricBlockEuRf.png".toLowerCase()
    );
    private final ContainerMenuElectricBlock container;
    private final String armorInv;
    private final String name;

    public ScreenElectricBlock(ContainerMenuElectricBlock container1) {
        super(container1);
        this.imageHeight = 167;
        this.componentList.clear();
        this.container = container1;

        this.armorInv = Localization.translate("EUStorage.gui.info.armor");
        this.name = Localization.translate(container.base.getName());
    }


    @Override
    protected Identifier getTexture() {
        if (this.container.base.energy.getSourceTier() == 1) {
            return Identifier.tryBuild(
                    Constants.MOD_ID,
                    "textures/gui/GUIElectricBlockEuRf1.png".toLowerCase()
            );
        }
        if (this.container.base.energy.getSourceTier() == 2) {
            return Identifier.tryBuild(
                    Constants.MOD_ID,
                    "textures/gui/GUIElectricBlockEuRf2.png".toLowerCase()
            );
        }

        return Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/gui/GUIElectricBlockEuRf.png".toLowerCase()
        );
    }

    @Override
    protected void drawForegroundLayer(GuiGraphicsExtractor poseStack, int par1, int par2) {
        super.drawForegroundLayer(poseStack, par1, par2);


        String tooltip =
                "EF: " + ModUtils.getString(this.container.base.energy.getEnergy()) + "/" + ModUtils.getString(this.container.base.energy.getCapacity());
        new TooltipWidget(this, 62, 27, 79, 22).withTooltip(tooltip).drawForeground(poseStack, par1, par2);


        String output = Localization.translate(
                "EUStorage.gui.info.output",
                ModUtils.getString(EnergyNetGlobal.instance.getPowerFromTier(this.container.base.energy.getSourceTier())
                )
        );
        draw(poseStack, output, 77, 17, 4210752);


        handleUpgradeTooltip(par1, par2);


    }


    protected void drawBackgroundAndTitle(GuiGraphicsExtractor poseStack, float partialTicks, int mouseX, int mouseY) {
        bindTexture(getTexture());
        int j = guiLeft;
        int k = guiTop;
        drawTexturedModalRect(poseStack, j, k, 0, 0, this.imageWidth, this.imageHeight);

        bindTexture(Identifier.tryBuild(Constants.MOD_ID, "textures/gui/infobutton.png"));
        drawTexturedModalRect(poseStack, j + 3, k + 3, 0, 0, 10, 10);
        bindTexture(getTexture());
        if (this.container.base.energy.getEnergy() > 0.0D) {
            int i1 = (int) (78.0F * this.container.base.getChargeLevel());

            drawTexturedModalRect(poseStack, j + 62, k + 27, 176, 0, i1 + 1, 22);
        }
        int textWidth = this.getStringWidth(name);
        float scale = 1.0f;


        if (textWidth > 120) {
            scale = 120f / textWidth;
        }

        org.joml.Matrix3x2fStack pose = poseStack.pose();
        pose.pushMatrix();
        pose.scale(scale, scale);


        int centerX = this.guiLeft + this.imageWidth / 2;
        int textX = (int) ((centerX / scale) - (textWidth / 2.0f));
        int textY = (int) ((this.guiTop + 6) / scale);


        poseStack.text(Minecraft.getInstance().font, name, textX, textY, 0xFF404040, false);
        pose.scale(1 / scale, 1 / scale);

        pose.popMatrix();
    }

    private void handleUpgradeTooltip(int mouseX, int mouseY) {
        if (mouseX >= 0 && mouseX <= 12 && mouseY >= 0 && mouseY <= 12) {
            List<String> text = new ArrayList<>();
            text.add(Localization.translate("iu.electricstorageinformation"));
            List<String> compatibleUpgrades = ListInformationUtils.storageinform;
            Iterator<String> var5 = compatibleUpgrades.iterator();
            String itemstack;
            while (var5.hasNext()) {
                itemstack = var5.next();
                text.add(itemstack);
            }

            this.drawTooltip(mouseX, mouseY, text);
        }
    }

}
