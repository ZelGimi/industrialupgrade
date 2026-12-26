package com.denfop.integration.jei.peralloysmelter;

import com.denfop.integration.jei.JeiIngredientHelper;
import com.denfop.integration.jei.IJeiVariantRecipe;
import com.denfop.api.Recipes;
import com.denfop.api.recipe.BaseMachineRecipe;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PerAlloySmelterHandler implements IJeiVariantRecipe {
    private List<List<ItemStack>> inputVariants = new java.util.ArrayList<>();

    public static final List<PerAlloySmelterHandler> recipes = new ArrayList<>();
    public final ItemStack input, input1, input2, input3, input4, output;
    public final short temperature;
    private final BaseMachineRecipe container;

    public PerAlloySmelterHandler(
            ItemStack input,
            ItemStack input1,
            ItemStack input2,
            ItemStack input3,
            ItemStack input4,
            ItemStack output,
            final short temperature,
            BaseMachineRecipe container) {
        this.input = input;
        this.input1 = input1;
        this.input2 = input2;
        this.input3 = input3;
        this.input4 = input4;
        this.output = output;
        this.temperature = temperature;
        this.container = container;
        JeiIngredientHelper.attachInputVariants(this, container);
    }

    public static List<PerAlloySmelterHandler> getRecipes() {
        if (recipes.isEmpty()) {
            initRecipes();
        }
        return recipes;
    }

    public static PerAlloySmelterHandler addRecipe(
            ItemStack input,
            ItemStack input1,
            ItemStack input2,
            ItemStack input3,
            ItemStack input4,
            ItemStack output,
            final short temperature,
            BaseMachineRecipe container) {
        PerAlloySmelterHandler recipe = new PerAlloySmelterHandler(input, input1, input2, input3, input4, output,
                temperature, container);
        if (recipes.contains(recipe)) {
            return null;
        }
        recipes.add(recipe);
        return recipe;
    }

    public static PerAlloySmelterHandler getRecipe(ItemStack is) {
        if (is == null || is.isEmpty()) {
            return null;
        }
        for (PerAlloySmelterHandler recipe : recipes) {
            if (recipe.matchesInput(is)) {
                return recipe;
            }
        }
        return null;
    }

    public static void initRecipes() {
        for (BaseMachineRecipe container : Recipes.recipes.getRecipeList("peralloysmelter")) {
            try {
                addRecipe(container.input.getInputs().get(0).getInputs().get(0),
                        container.input.getInputs().get(1).getInputs().get(0),
                        container.input.getInputs().get(2).getInputs().get(0), container.input.getInputs().get(3).getInputs()
                        .get(0),
                        container.input.getInputs().get(4).getInputs().get(0),
                        container.getOutput().items.get(0), container.getOutput().metadata.getShort("temperature"),
                        container
                );
            } catch (Exception e) {
                System.out.println(2);
            }
        }
    }

    public BaseMachineRecipe getContainer() {
        return container;
    }

    public ItemStack getInput() {
        return input;
    }

    public ItemStack getInput1() {
        return input1;
    }

    public ItemStack getInput2() {
        return input2;
    }

    public ItemStack getInput3() {
        return input3;
    }

    public ItemStack getInput4() {
        return input4;
    }

    public ItemStack getOutput() {
        return output.copy();
    }

    public boolean matchesInput(ItemStack is) {
        return true;
    }

    public List<ItemStack> getInputs() {
        return Arrays.asList(input, input1, input2, input3, input4);
    }

    @Override
    public void setInputVariants(final List<List<ItemStack>> inputVariants) {
        this.inputVariants = inputVariants == null ? new java.util.ArrayList<>() : inputVariants;
    }

    @Override
    public List<ItemStack> getInputVariants(final int slot, final ItemStack fallback) {
        return JeiIngredientHelper.getInputVariants(this.inputVariants, slot, fallback);
    }
}
