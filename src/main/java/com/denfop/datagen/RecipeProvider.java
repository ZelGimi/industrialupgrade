package com.denfop.datagen;

import com.denfop.api.Recipes;
import com.denfop.api.crafting.BaseRecipe;
import com.denfop.api.crafting.BaseShapelessRecipe;
import com.denfop.api.crafting.PartRecipe;
import com.denfop.api.recipe.BaseMachineRecipe;
import com.denfop.api.recipe.Input;
import com.denfop.api.recipe.RecipeOutput;
import com.denfop.datagen.furnace.FurnaceRecipe;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.recipe.IInputHandler;
import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.IngredientInput;
import com.denfop.recipes.BaseRecipes;
import com.denfop.recipes.FurnaceRecipes;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.data.recipes.packs.VanillaRecipeProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.Tags;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

import static com.denfop.datagen.furnace.FurnaceProvider.furnaceRecipeList;

public class RecipeProvider extends VanillaRecipeProvider {
    private static final String SHAPED_PATH =
            "workbench/shaped/";

    private static final String SHAPELESS_PATH =
            "workbench/shapeless/";

    private static final String FURNACE_PATH =
            "vanilla/furnace/";

    private static final String BLASTING_PATH =
            "vanilla/blasting/";

    public static int ID = 0;

    public RecipeProvider(PackOutput output) {
        super(output);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> consumer) {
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
                                    RecipeCategory.MISC,
                                    output.getItem(),
                                    output.getCount()
                            );

                    baseRecipe.getRecipeGrid()
                            .getGrids()
                            .get(0)
                            .forEach(shaped::pattern);

                    for (PartRecipe partRecipe : baseRecipe.getPartRecipe()) {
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
                            new InventoryChangeTrigger.TriggerInstance(
                                    ContextAwarePredicate.ANY,
                                    MinMaxBounds.Ints.ANY,
                                    MinMaxBounds.Ints.ANY,
                                    MinMaxBounds.Ints.ANY,
                                    new ItemPredicate[]{
                                            ItemPredicate.Builder.item()
                                                    .of(Blocks.COBBLESTONE)
                                                    .build()
                                    }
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
                                    RecipeCategory.MISC,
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
                            new InventoryChangeTrigger.TriggerInstance(
                                    ContextAwarePredicate.ANY,
                                    MinMaxBounds.Ints.ANY,
                                    MinMaxBounds.Ints.ANY,
                                    MinMaxBounds.Ints.ANY,
                                    new ItemPredicate[]{
                                            ItemPredicate.Builder.item()
                                                    .of(Blocks.COBBLESTONE)
                                                    .build()
                                    }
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

        FurnaceRecipes.recipe();

        furnaceRecipeList = new ArrayList<>(furnaceRecipeList);

        Set<String> usedFurnaceNames = new HashSet<>();
        Set<String> usedBlastingNames = new HashSet<>();

        for (FurnaceRecipe furnaceRecipe : furnaceRecipeList) {
            ItemStack inputStack = furnaceRecipe.getInput();
            ItemStack outputStack = furnaceRecipe.getOutput();

            String furnaceFileName = createUniqueFileName(
                    getOutputName(outputStack),
                    usedFurnaceNames
            );

            SimpleCookingRecipeBuilder.smelting(
                            Ingredient.of(inputStack),
                            RecipeCategory.MISC,
                            outputStack.getItem(),
                            furnaceRecipe.getXp(),
                            200
                    )
                    .unlockedBy(
                            "any",
                            new InventoryChangeTrigger.TriggerInstance(
                                    ContextAwarePredicate.ANY,
                                    MinMaxBounds.Ints.ANY,
                                    MinMaxBounds.Ints.ANY,
                                    MinMaxBounds.Ints.ANY,
                                    new ItemPredicate[]{
                                            ItemPredicate.Builder.item()
                                                    .of(Blocks.COBBLESTONE)
                                                    .build()
                                    }
                            )
                    )
                    .save(
                            consumer,
                            "industrialupgrade:"
                                    + FURNACE_PATH
                                    + furnaceFileName
                    );

            if (ItemTagProvider.containsInAnyTag(
                    inputStack,
                    Tags.Items.RAW_MATERIALS,
                    Tags.Items.ORES,
                    Tags.Items.DUSTS
            )) {
                IInputHandler inputHandler = Recipes.inputFactory;

                Recipes.recipes.addRecipe(
                        "furnace_test",
                        new BaseMachineRecipe(
                                new Input(
                                        inputHandler.getInput(
                                                inputStack.copy(),
                                                inputStack.getCount()
                                        )
                                ),
                                new RecipeOutput(
                                        null,
                                        outputStack.copy()
                                )
                        )
                );

                String blastingFileName = createUniqueFileName(
                        getOutputName(outputStack),
                        usedBlastingNames
                );

                SimpleCookingRecipeBuilder.blasting(
                                Ingredient.of(inputStack),
                                RecipeCategory.MISC,
                                outputStack.getItem(),
                                furnaceRecipe.getXp(),
                                100
                        )
                        .unlockedBy(
                                "any",
                                new InventoryChangeTrigger.TriggerInstance(
                                        ContextAwarePredicate.ANY,
                                        MinMaxBounds.Ints.ANY,
                                        MinMaxBounds.Ints.ANY,
                                        MinMaxBounds.Ints.ANY,
                                        new ItemPredicate[]{
                                                ItemPredicate.Builder.item()
                                                        .of(Blocks.COBBLESTONE)
                                                        .build()
                                        }
                                )
                        )
                        .save(
                                consumer,
                                "industrialupgrade:"
                                        + BLASTING_PATH
                                        + blastingFileName
                        );
            }
        }

        IInputHandler inputHandler = Recipes.inputFactory;

        Recipes.recipes.addRecipe(
                "furnace_test",
                new BaseMachineRecipe(
                        new Input(
                                inputHandler.getInput(Items.RAW_COPPER)
                        ),
                        new RecipeOutput(
                                null,
                                new ItemStack(Items.COPPER_INGOT)
                        )
                )
        );

        Recipes.recipes.addRecipe(
                "furnace_test",
                new BaseMachineRecipe(
                        new Input(
                                inputHandler.getInput(Items.RAW_IRON)
                        ),
                        new RecipeOutput(
                                null,
                                new ItemStack(Items.IRON_INGOT)
                        )
                )
        );

        Recipes.recipes.addRecipe(
                "furnace_test",
                new BaseMachineRecipe(
                        new Input(
                                inputHandler.getInput(Items.RAW_GOLD)
                        ),
                        new RecipeOutput(
                                null,
                                new ItemStack(Items.GOLD_INGOT)
                        )
                )
        );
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
