package com.denfop.integration.jei.pellets;

import com.denfop.Constants;
import com.denfop.blockentity.mechanism.BlockEntityPalletGenerator;
import net.minecraft.client.gui.Font;
import com.denfop.blockentity.mechanism.multimechanism.simple.BlockEntityOreWashing;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.blocks.mechanism.BlockMoreMachine3Entity;
import com.denfop.containermenu.ContainerMenuMultiMachine;
import com.denfop.integration.jei.IRecipeCategory;
import com.denfop.integration.jei.JEICompat;
import com.denfop.integration.jei.JeiInform;
import com.denfop.screen.ScreenMain;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;

public class PelletsCategory extends ScreenMain implements IRecipeCategory<PelletsHandler> {
    private final IDrawable bg;
    private final JeiInform jeiInform;

    public PelletsCategory(
            IGuiHelper guiHelper, JeiInform jeiInform
    ) {
        super(new ContainerMenuMultiMachine(Minecraft.getInstance().player,
                ((BlockEntityOreWashing) BlockMoreMachine3Entity.orewashing.getDummyTe()), 1, true
        ));
        this.jeiInform = jeiInform;
        this.title = net.minecraft.network.chat.Component.literal(getTitles());
        bg = guiHelper.createBlankDrawable(176, 84);
    }

    @Nonnull
    @Override
    public String getTitles() {
        return Localization.translate(JEICompat.getBlockStack(BlockBaseMachine3Entity.pallet_generator).getDescriptionId());
    }

    @Nonnull
    @Override
    public IDrawable getBackground() {
        return bg;
    }

    @Override
    public void draw(PelletsHandler recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics stack, double mouseX,
            double mouseY) {
        stack.fill(0, 0, 176, 84, 0xFF676767);
        stack.fill(1, 1, 175, 83, 0xFFE7E7E7);
        stack.fill(5, 5, 64, 61, 0xFFB6B6B6);
        stack.fill(68, 5, 171, 61, 0xFFF5F5F5);
        for (int i = 0; i < 6; i++) {
            int x = 8 + (i % 3) * 18;
            int y = 18 + (i / 3) * 18;
            stack.fill(x - 1, y - 1, x + 17, y + 17, 0xFF777777);
            stack.fill(x, y, x + 16, y + 16, 0xFFAAAAAA);
        }
        fit(stack, Localization.translate("iu.pellets.jei.count", recipe.getCol()), 8, 7, 53, 0x404040);
        fit(stack, Localization.translate("iu.pellets.jei.radiation"), 72, 8, 95, 0x404040);
        fit(stack, BlockEntityPalletGenerator.formatRadiation(recipe.getRadiationPerCycle()) + " ☢", 72, 19,
                95, 0x936200);
        fit(stack, Localization.translate("iu.pellets.jei.energy"), 72, 33, 95, 0x404040);
        fit(stack, "50 EF", 72, 44, 95, 0x166C36);
        fit(stack, Localization.translate("iu.pellets.jei.max", 500), 8, 68, 160, 0x404040);
    }

    private void fit(GuiGraphics stack, String text, int x, int y, int maxWidth, int color) {
        Font font = Minecraft.getInstance().font;
        float scale = Math.min(1.0F, maxWidth / (float) Math.max(1, font.width(text)));
        stack.pose().pushPose();
        stack.pose().translate(x, y, 0);
        stack.pose().scale(scale, scale, 1.0F);
        stack.drawString(font, text, 0, 0, color, false);
        stack.pose().popPose();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PelletsHandler recipe, IFocusGroup focuses) {
        for (int i = 0; i < recipe.getCol(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, 8 + (i % 3) * 18, 18 + (i / 3) * 18).addItemStack(recipe.getInput2());
        }
    }

    @Override
    public RecipeType<PelletsHandler> getRecipeType() {
        return jeiInform.recipeType;
    }

    protected ResourceLocation getTexture() {
        return ResourceLocation.tryBuild(Constants.MOD_ID, "textures/gui/guipallet.png");
    }
}
