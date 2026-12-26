package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.api.vein.common.Type;
import com.denfop.api.vein.common.VeinBase;
import com.denfop.api.widget.*;
import com.denfop.containermenu.ContainerMenuWirelessMineralQuarry;
import com.denfop.utils.Localization;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ScreenWirelessMineralQuarry<T extends ContainerMenuWirelessMineralQuarry> extends ScreenMain<ContainerMenuWirelessMineralQuarry> {


    public ScreenWirelessMineralQuarry(ContainerMenuWirelessMineralQuarry guiContainer) {
        super(guiContainer);
        this.addComponent(new ScreenWidget(this, 10, (this.imageHeight - 80) / 2,
                EnumTypeComponent.ENERGY,
                new WidgetDefault<>((this.container.base).energy)
        ));
        this.addWidget(new ImageInterfaceWidget(this, 0, 0, imageWidth, imageHeight));
    }

    private void handleUpgradeTooltip(int mouseX, int mouseY) {
        if (mouseX >= 3 && mouseX <= 15 && mouseY >= 3 && mouseY <= 15) {
            List<String> text = new ArrayList<>();
            text.add(Localization.translate("iu.wireless_mineral_vein.info"));
            List<String> compatibleUpgrades = new ArrayList<>();
            for (int i = 1; i < 6; i++) {
                compatibleUpgrades.add(Localization.translate("iu.wireless_mineral_vein.info" + i));
            }
            Iterator<String> var5 = compatibleUpgrades.iterator();
            String itemstack;
            while (var5.hasNext()) {
                itemstack = var5.next();
                text.add(itemstack);
            }

            this.drawTooltip(mouseX - 120, mouseY, text);
        }
    }

    @Override
    protected void drawForegroundLayer(GuiGraphicsExtractor poseStack, final int par1, final int par2) {
        super.drawForegroundLayer(poseStack, par1, par2);
        handleUpgradeTooltip(par1, par2);
        for (int i = 0, j = 0; i < 4; i++) {
            if (!this.container.base.invslot.get(i).isEmpty() && j < this.container.base.veinList.size()) {
                VeinBase vein = this.container.base.veinList.get(j);

                int col = vein.getCol();
                int colmax = vein.getMaxCol();
                boolean isOil = vein.getType() == Type.OIL;
                String name_vein;
                name_vein = com.denfop.utils.ModUtils.cleanComponentString(this.container.base.itemStacks.get(j).getHoverName().getString());
                j++;
                new TooltipWidget(this, 130, 8 + i * 18, 18, 18)
                        .withTooltip(name_vein + " " + col + (isOil ? "mb" : "") + "/" + colmax + (
                                isOil
                                        ?
                                        "mb"
                                        : "") + "\n" + "x: " + (vein.getChunk().x() << 4) + " z: " + (vein.getChunk().z() << 4))
                        .drawForeground(poseStack, par1, par2);
            }
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(GuiGraphicsExtractor poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        super.drawGuiContainerBackgroundLayer(poseStack, partialTicks, mouseX, mouseY);
        this.bindTexture();
        for (int i = 0, j = 0; i < 4; i++) {
            if (!this.container.base.invslot.get(i).isEmpty() && j < this.container.base.veinList.size()) {

                final int finalJ = j;
                ItemStack stack = this.container.base.itemStacks.get(finalJ);
                stack.setCount(1);
                new ItemStackWidget(this, 130, 8 + i * 18, () -> stack).drawBackground(poseStack,
                        guiLeft,
                        guiTop
                );
                j++;
            }
        }

        bindTexture(Identifier.tryBuild(Constants.MOD_ID, "textures/gui/infobutton.png"));
        drawTexturedModalRect(poseStack, this.guiLeft + 3, guiTop + 3, 0, 0, 10, 10);
    }

    public Identifier getTexture() {
        return Identifier.tryBuild(Constants.MOD_ID, "textures/gui/guimachine.png");
    }

}
