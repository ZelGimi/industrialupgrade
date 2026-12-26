package com.denfop.integration.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.inputs.IJeiInputHandler;
import mezz.jei.api.gui.inputs.IJeiUserInput;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class JeiInterface<T> implements mezz.jei.api.recipe.category.IRecipeCategory<T> {

    private final IRecipeCategory<T> instance;

    public JeiInterface(IRecipeCategory<T> instance) {
        this.instance = instance;
    }

    @Override
    public IRecipeType<T> getRecipeType() {
        return this.instance.getRecipeType();
    }

    @Override
    public Component getTitle() {
        Component title = this.instance.getTitle();
        if (!title.getString().isBlank()) {
            return title;
        }

        String localizedTitle = this.instance.getTitles();
        if (!localizedTitle.isBlank()) {
            return Component.literal(localizedTitle);
        }
        return Component.literal(this.getRecipeType().getUid().getPath().replace('_', ' '));
    }

    @Override
    public int getWidth() {
        return this.instance.getWidth();
    }

    @Override
    public int getHeight() {
        return this.instance.getHeight();
    }

    @Override
    public @Nullable IDrawable getIcon() {
        return this.instance.getIcon();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, T recipe, IFocusGroup focuses) {
        this.instance.setRecipe(builder, recipe, focuses);
    }

    @Override
    public void draw(T recipe, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        this.instance.getBackground().draw(graphics, 0, 0);
        this.instance.draw(recipe, slots, graphics, mouseX, mouseY);
    }

    @Override
    public void getTooltip(ITooltipBuilder builder, T recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
        this.instance.getTooltip(builder, recipe, slots, mouseX, mouseY);
        if (this.instance instanceof IInteractiveJeiCategory<?> interactive) {
            @SuppressWarnings("unchecked")
            IInteractiveJeiCategory<T> category = (IInteractiveJeiCategory<T>) interactive;
            builder.addAll(category.getTooltipStrings(recipe, slots, mouseX, mouseY));
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, T recipe, IFocusGroup focuses) {
        this.instance.createRecipeExtras(builder, recipe, focuses);
        if (this.instance instanceof IInteractiveJeiCategory<?> interactive) {
            @SuppressWarnings("unchecked")
            IInteractiveJeiCategory<T> category = (IInteractiveJeiCategory<T>) interactive;
            ScreenRectangle area = new ScreenRectangle(0, 0, getWidth(), getHeight());
            builder.addInputHandler(new IJeiInputHandler() {
                @Override
                public ScreenRectangle getArea() {
                    return area;
                }

                @Override
                public boolean handleInput(double mouseX, double mouseY, IJeiUserInput input) {
                    return category.handleInput(recipe, mouseX, mouseY, input.getKey(), input.isSimulate());
                }
            });
        }
    }
}
