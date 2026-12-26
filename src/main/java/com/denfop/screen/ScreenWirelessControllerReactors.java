package com.denfop.screen;

import net.minecraft.client.input.MouseButtonEvent;
import com.denfop.Constants;
import com.denfop.api.widget.ItemStackWidget;
import com.denfop.api.widget.TooltipWidget;
import com.denfop.blockentity.mechanism.multiblocks.base.BlockEntityMultiBlockBase;
import com.denfop.containermenu.ContainerMenuWirelessControllerReactors;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.datacomponent.ReactorData;
import com.denfop.network.packet.PacketUpdateServerTile;
import com.denfop.utils.Localization;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ScreenWirelessControllerReactors<T extends ContainerMenuWirelessControllerReactors> extends ScreenMain<ContainerMenuWirelessControllerReactors> {


    public ScreenWirelessControllerReactors(ContainerMenuWirelessControllerReactors guiContainer) {
        super(guiContainer);

    }

    @Override
    protected void onIndustrialClick(MouseButtonEvent mouseEvent, boolean doubleClick) {
        int i = (int) mouseEvent.x();
        int j = (int) mouseEvent.y();
        super.onIndustrialClick(mouseEvent, doubleClick);
        int xMin = guiLeft;
        int yMin = guiTop;
        int x = i - xMin;
        int y = j - yMin;
        for (int index = 0; index < 12; index++) {
            if (x >= 28 + (index / 3) * 36 && x < 46 + (index / 3) * 36) {
                if (y >= 28 + (index % 3) * 18 && y < 46 + (index % 3) * 18) {
                    if (!this.container.base.itemStacks.get(index).isEmpty()) {
                        BlockEntityMultiBlockBase tileMultiBlockBase = this.container.base.tileMultiBlockBaseList.get((int) index);
                        if (tileMultiBlockBase != null && tileMultiBlockBase.isFull() && !tileMultiBlockBase.isRemoved()) {
                            this.container.base.updateTileServer(Minecraft.getInstance().player, index);
                            new PacketUpdateServerTile(this.container.base, index);
                        }
                    }
                }
            }
        }
    }

    private void handleUpgradeTooltip(int mouseX, int mouseY) {
        if (mouseX >= 3 && mouseX <= 15 && mouseY >= 3 && mouseY <= 15) {
            List<String> text = new ArrayList<>();
            text.add(Localization.translate("iu.wireless_reactor_controller.info"));
            List<String> compatibleUpgrades = new ArrayList<>();
            for (int i = 1; i < 7; i++) {
                compatibleUpgrades.add(Localization.translate("iu.wireless_reactor_controller.info" + i));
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
    protected void drawForegroundLayer(GuiGraphicsExtractor poseStack, int par1, final int par2) {
        super.drawForegroundLayer(poseStack, par1, par2);
        handleUpgradeTooltip(par1, par2);
        for (int i = 0; i < 12; i++) {
            if (!this.container.base.invslot.get(i).isEmpty()) {
                ItemStack stack = this.container.base.itemStacks.get(i);
                if (!stack.isEmpty()) {
                    @Nullable ReactorData reactorData = container.base.invslot.get(i).get(DataComponentsInit.REACTOR_DATA);
                    BlockPos pos = reactorData.pos();
                    new TooltipWidget(this, 28 + (i / 3) * 36, 28 + (i % 3) * 18, 18, 18).withTooltip(com.denfop.utils.ModUtils.cleanComponentString(stack.getDisplayName().getString()) + "\n" + "x" +
                            ": " + pos.getX() + " y: " + pos.getY() + " z: " + pos.getZ()).drawForeground(poseStack, par1, par2);
                }
            }
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(GuiGraphicsExtractor poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        super.drawGuiContainerBackgroundLayer(poseStack, partialTicks, mouseX, mouseY);
        this.bindTexture();
        for (int i = 0; i < 12; i++) {
            if (!this.container.base.invslot.get(i).isEmpty()) {
                ItemStack stack = this.container.base.itemStacks.get(i);
                if (!stack.isEmpty()) {
                    new ItemStackWidget(this, 28 + (i / 3) * 36, 28 + (i % 3) * 18, () -> stack).drawBackground(
                            poseStack, this.guiLeft,
                            this.guiTop
                    );
                }
            }
        }
        bindTexture(Identifier.tryBuild(Constants.MOD_ID, "textures/gui/infobutton.png"));
        drawTexturedModalRect(poseStack, this.guiLeft + 3, guiTop + 3, 0, 0, 10, 10);
    }

    public Identifier getTexture() {
        return Identifier.tryBuild(Constants.MOD_ID, "textures/gui/guimachine.png");
    }

}
