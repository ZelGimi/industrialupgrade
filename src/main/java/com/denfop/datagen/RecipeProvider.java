package com.denfop.datagen;

import com.denfop.api.Recipes;
import com.denfop.api.crafting.BaseRecipe;
import com.denfop.api.crafting.BaseShapelessRecipe;
import com.denfop.api.crafting.PartRecipe;
import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.IngredientInput;
import com.denfop.recipes.BaseRecipes;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.Registry;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import java.util.function.Consumer;

public class RecipeProvider extends net.minecraft.data.recipes.RecipeProvider {
    private static final String SHAPED_PATH =
            "workbench/shaped/";

    private static final String SHAPELESS_PATH =
            "workbench/shapeless/";

    public RecipeProvider(DataGenerator generator) {
        super(generator);
    }

    @Override
    protected void buildCraftingRecipes(
            Consumer<FinishedRecipe> consumer
    ) {
        BaseRecipes.init();

        Map<String, Recipe> recipes =
                new TreeMap<>(Recipes.getRecipeMap());

        Set<String> usedShapedNames = new HashSet<>();
        Set<String> usedShapelessNames = new HashSet<>();

        for (Map.Entry<String, Recipe> entry : recipes.entrySet()) {
            String recipeId = entry.getKey();
            Recipe recipe = entry.getValue();

            try {
                if (recipe instanceof BaseRecipe baseRecipe) {
                    ItemStack output = baseRecipe.getOutput();

                    String fileName = createUniqueFileName(
                            getOutputName(output),
                            usedShapedNames
                    );

                    ShapedRecipeBuilder shaped =
                            ShapedRecipeBuilder.shaped(
                                    output.getItem(),
                                    output.getCount()
                            );

                    baseRecipe.getRecipeGrid()
                            .getGrids()
                            .get(0)
                            .forEach(shaped::pattern);

                    for (PartRecipe partRecipe :
                            baseRecipe.getPartRecipe()) {
                        Character character =
                                partRecipe.getIndex().charAt(0);

                        IInputItemStack recipeInput =
                                partRecipe.getInput();

                        shaped.define(
                                character,
                                new IngredientInput(recipeInput).getInput()
                        );
                    }

                    shaped.unlockedBy(
                            "any",
                            InventoryChangeTrigger.TriggerInstance.hasItems(
                                    Items.AIR
                            )
                    );

                    Recipes.registerRecipe(
                            consumer,
                            shaped,
                            (SHAPED_PATH + fileName)
                                    .toLowerCase(Locale.ROOT)
                    );
                } else if (recipe instanceof BaseShapelessRecipe baseShapelessRecipe) {
                    ItemStack output = baseShapelessRecipe.getOutput();

                    String fileName = createUniqueFileName(
                            getOutputName(output),
                            usedShapelessNames
                    );

                    ShapelessRecipeBuilder shapeless =
                            ShapelessRecipeBuilder.shapeless(
                                    output.getItem(),
                                    output.getCount()
                            );

                    for (IInputItemStack recipeInput :
                            baseShapelessRecipe.getRecipeInputList()) {
                        shapeless.requires(
                                new IngredientInput(recipeInput).getInput()
                        );
                    }

                    shapeless.unlockedBy(
                            "any",
                            InventoryChangeTrigger.TriggerInstance.hasItems(
                                    Items.AIR
                            )
                    );

                    Recipes.registerRecipe(
                            consumer,
                            shapeless,
                            (SHAPELESS_PATH + fileName)
                                    .toLowerCase(Locale.ROOT)
                    );
                }
            } catch (Exception e) {
                System.err.println(
                        "[RecipeProvider] Failed to generate recipe: "
                                + recipeId
                );

                e.printStackTrace();
            }
        }
    }

    private static String getOutputName(ItemStack output) {
        if (output == null || output.isEmpty()) {
            return "empty";
        }

        ResourceLocation itemId =
                Registry.ITEM.getKey(output.getItem());

        if (itemId == null) {
            return "empty";
        }

        return itemId.getPath();
    }

    private static String createUniqueFileName(
            String baseName,
            Set<String> usedFileNames
    ) {
        if (baseName == null || baseName.isBlank()) {
            baseName = "empty";
        }

        baseName = baseName
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9_\\-]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_", "")
                .replaceAll("_$", "");

        if (baseName.isEmpty()) {
            baseName = "empty";
        }

        if (usedFileNames.add(baseName)) {
            return baseName;
        }

        int index = 1;

        while (true) {
            String candidate = baseName + "_" + index;

            if (usedFileNames.add(candidate)) {
                return candidate;
            }

            index++;
        }
    }
}
