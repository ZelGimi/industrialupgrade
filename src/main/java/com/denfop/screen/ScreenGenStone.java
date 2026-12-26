package com.denfop.screen;

import net.minecraft.client.input.MouseButtonEvent;
import com.denfop.Constants;
import com.denfop.api.widget.*;
import com.denfop.blockentity.mechanism.BlockEntityBaseGenStone;
import com.denfop.componets.ComponentSoundButton;
import com.denfop.containermenu.ContainerMenuGenStone;
import com.denfop.network.packet.PacketUpdateServerTile;
import com.denfop.utils.Localization;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

public class ScreenGenStone<T extends ContainerMenuGenStone> extends ScreenMain<ContainerMenuGenStone> {

    public final ContainerMenuGenStone container;

    public ScreenGenStone(ContainerMenuGenStone container1) {
        super(container1);
        this.container = container1;
        this.componentList.clear();
        this.addComponent(new ScreenWidget(this, 3, 14, EnumTypeComponent.SOUND_BUTTON,
                new WidgetDefault<>(new ComponentSoundButton(this.container.base, 10, this.container.base))
        ));
        this.addComponent(new ScreenWidget(this, 10, 36, EnumTypeComponent.ENERGY,
                new WidgetDefault<>(container.base.energy)
        ));
    }

    protected void onIndustrialClick(MouseButtonEvent mouseEvent, boolean doubleClick) {
        int i = (int) mouseEvent.x();
        int j = (int) mouseEvent.y();
        super.onIndustrialClick(mouseEvent, doubleClick);
        int xMin = (this.width - this.imageWidth) / 2;
        int yMin = (this.height - this.imageHeight) / 2;
        int x = i - xMin;
        int y = j - yMin;
        if (x >= 62 && x <= 79 && y >= 63 && y <= 80) {
            new PacketUpdateServerTile(this.container.base, 0);
        }
    }

    @Override
    protected void drawForegroundLayer(GuiGraphicsExtractor poseStack, final int mouseX, final int mouseY) {
        super.drawForegroundLayer(poseStack, mouseX, mouseY);

        new TooltipWidget(this, 63, 64, 18, 18)
                .withTooltip(Localization.translate("message.text.mode") + ": " +
                        (this.container.base.getMode() == BlockEntityBaseGenStone.Mode.SAND ?
                                com.denfop.utils.ModUtils.cleanComponentString(new ItemStack(Blocks.SAND).getDisplayName().getString()) :
                                this.container.base.getMode() == BlockEntityBaseGenStone.Mode.GRAVEL
                                        ?
                                        com.denfop.utils.ModUtils.cleanComponentString(new ItemStack(Blocks.GRAVEL).getDisplayName().getString())
                                        : com.denfop.utils.ModUtils.cleanComponentString(new ItemStack(Blocks.COBBLESTONE).getDisplayName().getString())
                        ))
                .drawForeground(poseStack, mouseX
                        , mouseY);
    }

    protected void drawBackgroundAndTitle(GuiGraphicsExtractor poseStack, float partialTicks, int mouseX, int mouseY) {
        this.bindTexture();
        this.drawTexturedModalRect(poseStack, this.guiLeft(), this.guiTop(), 0, 0, this.imageWidth, this.imageHeight);
    }

    protected void renderBg(GuiGraphicsExtractor poseStack, float f, int x, int y) {
        super.renderBg(poseStack, f, x, y);


        bindTexture(getTexture());


        if (this.container.base.output == null) {
            new ItemStackWidget(this, 64,
                    28, () -> new ItemStack(Blocks.STONE)
            ).drawBackground(poseStack, guiLeft(), guiTop());
        } else {
            switch (this.container.base.getMode()) {
                case SAND:
                    new ItemStackWidget(this, 64,
                            28, () -> new ItemStack(Blocks.SAND)
                    ).drawBackground(poseStack, guiLeft(), guiTop());
                    break;
                case GRAVEL:
                    new ItemStackWidget(this, 64,
                            28, () -> new ItemStack(Blocks.GRAVEL)
                    ).drawBackground(poseStack, guiLeft(), guiTop());
                    break;
                case COBBLESTONE:
                    new ItemStackWidget(this, 64,
                            28, () -> new ItemStack(Blocks.COBBLESTONE)
                    ).drawBackground(poseStack, guiLeft(), guiTop());
                    break;
            }
        }


        switch (this.container.base.getMode()) {
            case SAND:
                new ItemStackWidget(this, 63,
                        64, () -> new ItemStack(Blocks.SAND)
                ).drawBackground(poseStack, guiLeft(), guiTop());
                break;
            case GRAVEL:
                new ItemStackWidget(this, 63,
                        64, () -> new ItemStack(Blocks.GRAVEL)
                ).drawBackground(poseStack, guiLeft(), guiTop());
                break;
            case COBBLESTONE:
                new ItemStackWidget(this, 63,
                        64, () -> new ItemStack(Blocks.COBBLESTONE)
                ).drawBackground(poseStack, guiLeft(), guiTop());
                break;
        }

    }


    public Identifier getTexture() {
        return Identifier.tryBuild(Constants.MOD_ID, "textures/gui/GuiGenStone.png".toLowerCase());
    }

}
