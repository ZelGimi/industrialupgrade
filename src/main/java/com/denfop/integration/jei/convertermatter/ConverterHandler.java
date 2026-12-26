package com.denfop.integration.jei.convertermatter;

import com.denfop.api.Recipes;
import com.denfop.api.recipe.BaseMachineRecipe;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ConverterHandler {
    private final List<ItemStack> templates;
    private final ItemStack output;
    private final double[] amounts = new double[8];
    private final String[] formattedAmounts = new String[8];

    private ConverterHandler(BaseMachineRecipe recipe) {
        this.templates = recipe.input.getInputs().get(0).getInputs().stream().map(ItemStack::copy).toList();
        this.output = recipe.output.items.get(0).copy();
        for (int i = 0; i < amounts.length; i++) {
            amounts[i] = recipe.output.metadata.getDouble("quantitysolid_" + i);
            formattedAmounts[i] = Double.isFinite(amounts[i])
                    ? BigDecimal.valueOf(amounts[i]).stripTrailingZeros().toPlainString() : "";
        }
    }

    public static List<ConverterHandler> getRecipes() {
        List<ConverterHandler> recipes = new ArrayList<>();
        var source = Recipes.recipes.getRecipeList("converter");
        if (source == null)
            return recipes;
        for (BaseMachineRecipe recipe : source) {
            if (recipe.output == null || recipe.output.metadata == null || recipe.output.items == null
                    || recipe.output.items.isEmpty() || recipe.output.items.get(0).isEmpty()
                    || recipe.input == null || recipe.input.getInputs().isEmpty()
                    || recipe.input.getInputs().get(0).getInputs().isEmpty())
                continue;
            recipes.add(new ConverterHandler(recipe));
        }
        return recipes;
    }

    public List<ItemStack> getTemplates() {
        return templates.stream().map(ItemStack::copy).toList();
    }

    public ItemStack getOutput() {
        return output.copy();
    }

    public double getAmount(int index) {
        return amounts[index];
    }

    public String getFormattedAmount(int index) {
        return formattedAmounts[index];
    }
}
