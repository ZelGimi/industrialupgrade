package com.denfop.datagen;

import com.denfop.api.Recipes;
import com.denfop.api.crafting.BaseRecipe;
import com.denfop.api.crafting.BaseShapelessRecipe;
import com.denfop.datagen.furnace.FurnaceRecipe;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.recipes.BaseRecipes;
import com.denfop.recipes.FurnaceRecipes;
import net.minecraft.advancements.criterion.InventoryChangeTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CookingBookCategory;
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

public class RecipeProvider extends net.minecraft.data.recipes.RecipeProvider {

    private static final String WORKBENCH_PATH = "workbench/";

    private static final String SHAPED_PATH =
            WORKBENCH_PATH + "shaped/";

    private static final String SHAPELESS_PATH =
            WORKBENCH_PATH + "shapeless/";

    private static final String FURNACE_PATH =
             "vanilla/furnace/";

    private static final String BLASTING_PATH =
            "vanilla/blasting/";

    private RecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    public static final class Runner extends net.minecraft.data.recipes.RecipeProvider.Runner {
        public Runner(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> registries) {
            super(packOutput, registries);
        }

        @Override
        protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
            return new RecipeProvider(registries, output);
        }

        @Override
        public String getName() {
            return "Industrial Upgrade crafting and cooking recipes";
        }
    }

    @Override
    protected void buildRecipes() {
        RecipeOutput recipeOutput = this.output;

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
                                    output
                            );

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
                                    output
                            );

                    shapeless.add(baseShapelessRecipe);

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

            } catch (RuntimeException failure) {
                throw new IllegalStateException("Failed to generate recipe " + entry.getKey(), failure);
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
                            Ingredient.of(input.getItem()),
                            RecipeCategory.MISC,
                            output.has(DataComponents.FOOD) ? CookingBookCategory.FOOD : blockOrMisc(output),
                            ItemStackTemplate.fromNonEmptyStack(output),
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
                                Ingredient.of(input.getItem()),
                                RecipeCategory.MISC,
                                blockOrMisc(output),
                                ItemStackTemplate.fromNonEmptyStack(output),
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


    private static CookingBookCategory blockOrMisc(ItemStack output) {
        return output.getItem() instanceof BlockItem ? CookingBookCategory.BLOCKS : CookingBookCategory.MISC;
    }

    private static String getOutputName(ItemStack output) {

        if (output == null || output.isEmpty()) {
            return "empty";
        }

        Identifier itemId =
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