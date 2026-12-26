package com.denfop.recipes;

import com.denfop.api.Recipes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class RecipeWateringCan {
    public static void register() {
        var wateringCans = OptionalRecipeItems.resolve("wateringcan",
                "simple_watering_can",
                "adv_watering_can",
                "imp_watering_can");
        if (wateringCans.isEmpty()) return;

        Recipes.recipe.addRecipe(new ItemStack(wateringCans.get(0)), "  A", "AB ", "AAA",

                Character.valueOf('A'), "c:plates/bismuth",

                Character.valueOf('B'), Items.WATER_BUCKET);
        Recipes.recipe.addRecipe(new ItemStack(wateringCans.get(1)), "  A", "AB ", "AAA",

                Character.valueOf('A'), "c:plates/muntsa",

                Character.valueOf('B'), wateringCans.get(0));
        Recipes.recipe.addRecipe(new ItemStack(wateringCans.get(2)), "  A", "AB ", "AAA",

                Character.valueOf('A'), "c:plates/stellite",

                Character.valueOf('B'), wateringCans.get(1));
    }
}
