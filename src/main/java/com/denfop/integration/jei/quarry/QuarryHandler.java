package com.denfop.integration.jei.quarry;


import com.denfop.IUCore;
import com.denfop.blockentity.mechanism.quarry.QuarryItem;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class QuarryHandler {

    private static final List<QuarryHandler> recipes = new ArrayList<>();
    private final ItemStack output;

    public QuarryHandler(ItemStack output) {
        this.output = output;
    }

    public static List<QuarryHandler> getRecipes() {
        if (recipes.isEmpty()) {
            initRecipes();
        }
        return recipes;
    }

    public static QuarryHandler addRecipe(ItemStack output) {
        QuarryHandler recipe = new QuarryHandler(output);
        if (recipes.contains(recipe)) {
            return null;
        }
        recipes.add(recipe);
        return recipe;
    }

    public static QuarryHandler getRecipe(ItemStack is) {
        if (is == null || is.isEmpty()) {
            return null;
        }
        for (QuarryHandler recipe : recipes) {
            if (recipe.matchesInput(is)) {
                return recipe;
            }
        }
        return null;
    }

    public static void initRecipes() {
        for (QuarryItem container : IUCore.list_quarry) {
            addRecipe(container.getStack());

        }
    }


    public ItemStack getOutput() {
        return output.copy();
    }

    public boolean matchesInput(ItemStack is) {
        return is.getItem() == output.getItem();
    }

}
