package com.denfop.items.storage;

import com.denfop.client.fluid.FluidAppearance;
import com.denfop.client.gui.GuiDraw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

public class ClientItemGridTooltipComponent implements ClientTooltipComponent {

    private static final int CELL_SIZE = 18;
    private static final int COLUMNS = 9;

    private final List<ItemGridTooltipComponent.Entry> entries;

    public ClientItemGridTooltipComponent(ItemGridTooltipComponent component) {
        this.entries = component.entries();
    }

    private static String formatCount(long value) {
        if (value >= 1_000_000_000L) return String.format("%.1fB", value / 1_000_000_000.0);
        if (value >= 1_000_000L) return String.format("%.1fM", value / 1_000_000.0);
        if (value >= 1_000L) return String.format("%.1fK", value / 1_000.0);
        return String.valueOf(value);
    }

    @Override
    public int getHeight(Font font) {
        int rows = Math.max(1, (int) Math.ceil(entries.size() / (double) COLUMNS));
        return rows * CELL_SIZE;
    }

    @Override
    public int getWidth(Font font) {
        int columns = Math.min(COLUMNS, Math.max(1, entries.size()));
        return columns * CELL_SIZE;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor guiGraphics) {
        for (int i = 0; i < entries.size(); i++) {
            ItemGridTooltipComponent.Entry entry = entries.get(i);

            int col = i % COLUMNS;
            int row = i / COLUMNS;

            int drawX = x + col * CELL_SIZE;
            int drawY = y + row * CELL_SIZE;

            if (entry instanceof ItemGridTooltipComponent.EntryItem itemEntry) {
                renderItemEntry(font, guiGraphics, drawX, drawY, itemEntry);
            } else if (entry instanceof ItemGridTooltipComponent.EntryFluid fluidEntry) {
                renderFluidEntry(font, guiGraphics, drawX, drawY, fluidEntry);
            }
        }
    }

    private void renderItemEntry(Font font, GuiGraphicsExtractor guiGraphics, int x, int y,
                                 ItemGridTooltipComponent.EntryItem entry) {
        ItemStack stack = entry.stack();
        guiGraphics.item(stack, x, y);
        guiGraphics.itemDecorations(font, stack, x, y, formatCount(entry.count()));
    }

    private void renderFluidEntry(Font font, GuiGraphicsExtractor guiGraphics, int x, int y,
                                  ItemGridTooltipComponent.EntryFluid entry) {
        FluidStack fluidStack = entry.stack();
        if (fluidStack.isEmpty()) {
            return;
        }

        FluidAppearance fluidExtensions =
                FluidAppearance.of(fluidStack.getFluid());

        Identifier stillTexture = fluidExtensions.stillTexture();
        if (stillTexture == null) {
            return;
        }

        var atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        TextureAtlasSprite sprite = atlas.getSprite(stillTexture);
        int tint = fluidExtensions.tint(fluidStack);
        if ((tint & 0xFF000000) == 0) {
            tint |= 0xFF000000;
        }
        GuiDraw.blitAtlasRegion(guiGraphics, atlas.getTextureView(), atlas.getSampler(),
                x + 1, y + 1, 16, 16, sprite.getU0(), sprite.getU1(), sprite.getV0(), sprite.getV1(), tint);

        String countText = formatCount(entry.count());
        guiGraphics.text(font, countText, x + 1, y + 10, 0xFFFFFFFF, true);
    }
}
