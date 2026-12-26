package com.denfop.integration.jei;

import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.network.chat.Component;

public interface IRecipeCategory<T> extends mezz.jei.api.recipe.category.IRecipeCategory<T> {
    @Override
    default Component getTitle() {
        return Component.literal(getTitles());
    }

    IDrawable getBackground();

    @Override
    default int getWidth() {
        return getBackground().getWidth();
    }

    @Override
    default int getHeight() {
        return getBackground().getHeight();
    }

    String getTitles();

    @Override
    default IDrawable getIcon() {
        return null;
    }
}
