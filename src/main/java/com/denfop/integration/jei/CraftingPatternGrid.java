package com.denfop.integration.jei;


final class CraftingPatternGrid {

    private CraftingPatternGrid() {}

    static int slot(int index, int width, int height) {
        if (width < 1 || width > 3 || height < 1 || height > 3 || index < 0 || index >= width * height) {
            throw new IllegalArgumentException("Invalid crafting grid position");
        }
        int x = index % width + (width == 1 ? 1 : 0);
        int y = index / width + (height == 1 || width == 3 && height == 2 ? 1 : 0);
        return y * 3 + x;
    }
}
