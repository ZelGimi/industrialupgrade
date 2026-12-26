package com.denfop.datagen;

import com.denfop.api.Recipes;
import com.denfop.api.crafting.BaseRecipe;
import com.denfop.api.crafting.BaseShapelessRecipe;
import com.denfop.api.crafting.CraftingIngredients;
import com.denfop.datagen.furnace.FurnaceRecipe;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.recipe.IInputItemStack;
import com.denfop.recipes.BaseRecipes;
import com.denfop.recipes.FurnaceRecipes;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.recipes.packs.VanillaRecipeProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

import static com.denfop.datagen.furnace.FurnaceProvider.furnaceRecipeList;

public class RecipeProvider extends VanillaRecipeProvider {
    private static final String WORKBENCH_PATH = "workbench/";

    private static final String SHAPED_PATH =
            WORKBENCH_PATH + "shaped/";

    private static final String SHAPELESS_PATH =
            WORKBENCH_PATH + "shapeless/";

    private static final String FURNACE_PATH =
    "vanilla/furnace/";

    private static final String BLASTING_PATH =
            "vanilla/blasting/";

    public RecipeProvider(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider
    ) {
        super(output, lookupProvider);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        BaseRecipes.init();

        Map<String, Recipe> recipes =
                new TreeMap<>(Recipes.getRecipeMap());

        Set<String> usedShapedNames = new HashSet<>();
        Set<String> usedShapelessNames = new HashSet<>();

        for (Map.Entry<String, Recipe> entry : recipes.entrySet()) {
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
                                    RecipeCategory.MISC,
                                    output.getItem(),
                                    output.getCount()
                            );

                    baseRecipe.getRecipeGrid()
                            .getGrids()
                            .get(0)
                            .forEach(shaped::pattern);

                    shaped.add(baseRecipe);

                    shaped.unlockedBy(
                            "any",
                            InventoryChangeTrigger.TriggerInstance.hasItems(
                                    Items.AIR
                            )
                    );

                    Recipes.registerRecipe(
                            recipeOutput,
                            shaped,
                            (SHAPED_PATH + fileName).toLowerCase(Locale.ROOT)
                    );
                } else if (recipe instanceof BaseShapelessRecipe baseShapelessRecipe) {
                    ItemStack output = baseShapelessRecipe.getOutput();

                    String fileName = createUniqueFileName(
                            getOutputName(output),
                            usedShapelessNames
                    );

                    ShapelessRecipeBuilder shapeless =
                            ShapelessRecipeBuilder.shapeless(
                                    RecipeCategory.MISC,
                                    output.getItem(),
                                    output.getCount()
                            );

                    shapeless.add(baseShapelessRecipe);

                    for (IInputItemStack recipeInput :
                            baseShapelessRecipe.getRecipeInputList()) {
                        shapeless.requires(CraftingIngredients.of(recipeInput));
                    }

                    shapeless.unlockedBy(
                            "any",
                            InventoryChangeTrigger.TriggerInstance.hasItems(
                                    Items.AIR
                            )
                    );

                    Recipes.registerRecipe(
                            recipeOutput,
                            shapeless,
                            (SHAPELESS_PATH + fileName)
                                    .toLowerCase(Locale.ROOT)
                    );
                }
            } catch (Exception e) {
                System.err.println(
                        "[RecipeProvider] Failed to generate recipe: "
                                + entry.getKey()
                );

                e.printStackTrace();
            }
        }

        FurnaceRecipes.recipe();

        furnaceRecipeList = new ArrayList<>(furnaceRecipeList);

        Set<String> usedFurnaceNames = new HashSet<>();
        Set<String> usedBlastingNames = new HashSet<>();

        for (FurnaceRecipe furnaceRecipe : furnaceRecipeList) {
            ItemStack input = furnaceRecipe.getInput();
            ItemStack output = furnaceRecipe.getOutput();

            String furnaceFileName = createUniqueFileName(
                    getOutputName(output),
                    usedFurnaceNames
            );

            SimpleCookingRecipeBuilder.smelting(
                            Ingredient.of(input),
                            RecipeCategory.MISC,
                            output.getItem(),
                            furnaceRecipe.getXp(),
                            200
                    )
                    .unlockedBy(
                            "any",
                            InventoryChangeTrigger.TriggerInstance.hasItems(
                                    Items.AIR
                            )
                    )
                    .save(
                            recipeOutput,
                            "industrialupgrade:"
                                    + FURNACE_PATH
                                    + furnaceFileName
                    );

            if (ItemTagProvider.containsInAnyTag(
                    input,
                    Tags.Items.RAW_MATERIALS,
                    Tags.Items.ORES,
                    Tags.Items.DUSTS
            )) {
                String blastingFileName = createUniqueFileName(
                        getOutputName(output),
                        usedBlastingNames
                );

                SimpleCookingRecipeBuilder.blasting(
                                Ingredient.of(input),
                                RecipeCategory.MISC,
                                output.getItem(),
                                furnaceRecipe.getXp(),
                                100
                        )
                        .unlockedBy(
                                "any",
                                InventoryChangeTrigger.TriggerInstance.hasItems(
                                        Items.AIR
                                )
                        )
                        .save(
                                recipeOutput,
                                "industrialupgrade:"
                                        + BLASTING_PATH
                                        + blastingFileName
                        );
            }
        }
    }

    private static String getOutputName(ItemStack output) {
        if (output == null || output.isEmpty()) {
            return "empty";
        }

        ResourceLocation itemId =
                BuiltInRegistries.ITEM.getKey(output.getItem());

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
