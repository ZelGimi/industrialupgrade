package com.denfop.integration.jei.antiupgradeblock;

import com.denfop.integration.jei.JeiIngredientHelper;
import com.denfop.Constants;
import com.denfop.IUItem;
import com.denfop.integration.jei.IRecipeCategory;
import com.denfop.integration.jei.JeiInform;
import com.denfop.recipes.ItemStackHelper;
import com.denfop.utils.Localization;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;

public class AntiUpgradeBlockCategory extends Gui implements IRecipeCategory<AntiUpgradeBlockHandler> {
    private final IDrawableStatic bg;

    JeiInform jeiInform;

    public AntiUpgradeBlockCategory(
            final IGuiHelper guiHelper, JeiInform jeiInform
    ) {
        super(Minecraft.getInstance(), Minecraft.getInstance().getItemRenderer());
        this.jeiInform = jeiInform;
        this.title = net.minecraft.network.chat.Component.literal(getTitles());
        bg = guiHelper.createDrawable(new ResourceLocation(Constants.MOD_ID, "textures/gui/guiantiupgrade.png"),
                3, 3, 140,
                80
        );
    }

    @Override
    public RecipeType<AntiUpgradeBlockHandler> getRecipeType() {
        return jeiInform.recipeType;
    }

    @Nonnull
    @Override
    public String getTitles() {
        return Localization.translate(ItemStackHelper.fromData(IUItem.basemachine2, 1, 8).getDescriptionId());
    }

    @Nonnull
    @Override
    public IDrawable getBackground() {
        return bg;
    }

    @Override
    public IDrawable getIcon() {
        return null;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, AntiUpgradeBlockHandler recipes, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 102, 31).addItemStacks(JeiIngredientHelper.getInputVariants(recipes,
                0, recipes.getInput()));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 89, 59).addItemStack(recipes.getOutput());
    }

    protected ResourceLocation getTexture() {
        return new ResourceLocation(Constants.MOD_ID, "textures/gui/guiantiupgrade_jei.png");
    }
}
