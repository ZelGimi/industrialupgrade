package com.denfop.integration.jei.pellets;

import com.denfop.IUItem;
import com.denfop.blockentity.mechanism.BlockEntityPalletGenerator;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PelletsHandler {
    private static final List<PelletsHandler> recipes = new ArrayList<>();
    private final ItemStack input2;
    private final double input;
    private final int col;

    public PelletsHandler(
            double input, ItemStack input2, int col
    ) {
        this.input = input;
        this.input2 = input2;
        this.col = col;
    }

    public static List<PelletsHandler> getRecipes() {
        if (recipes.isEmpty()) {
            initRecipes();
        }
        return recipes;
    }

    public static PelletsHandler addRecipe(
            double input, ItemStack input2, int col
    ) {
        PelletsHandler recipe = new PelletsHandler(input, input2, col);
        if (recipes.contains(recipe)) {
            return null;
        }
        recipes.add(recipe);
        return recipe;
    }

    public static PelletsHandler getRecipe(ItemStack is) {
        if (is == null || is.isEmpty()) {
            return null;
        }
        for (PelletsHandler recipe : getRecipes()) {
            if (recipe.getInput2().is(is.getItem()))
                return recipe;
        }
        return null;
    }

    public static void initRecipes() {
        BlockEntityPalletGenerator.init();
        recipes.clear();
        BlockEntityPalletGenerator.integerMap.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .forEach(entry -> {
                    for (int count = 1; count <= 6; count++) {
                        addRecipe(BlockEntityPalletGenerator.combinedCoefficient(entry.getValue(), count),
                                entry.getKey().copy(), count);
            }
        });
    }

    public double getRadiationPerCycle() {
        return BlockEntityPalletGenerator.radiationPerCycle(input);
    }

    public double getInput() {
        return input;
    }

    public int getCol() {
        return col;
    }

    public ItemStack getInput2() {
        return input2;
    }
}
