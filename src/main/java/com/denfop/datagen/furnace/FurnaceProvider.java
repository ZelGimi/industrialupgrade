package com.denfop.datagen.furnace;

import com.denfop.api.Recipes;
import com.denfop.api.recipe.BaseMachineRecipe;
import com.denfop.api.recipe.Input;
import com.denfop.api.recipe.RecipeOutput;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.recipe.IInputHandler;
import com.denfop.recipes.FurnaceRecipes;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.core.Registry;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.Tags;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

import static net.minecraft.advancements.critereon.EntityPredicate.Composite.ANY;

public class FurnaceProvider extends net.minecraft.data.recipes.RecipeProvider {
    private static final String FURNACE_PATH =
            "workbench/vanilla/furnace/";

    private static final String BLASTING_PATH =
            "workbench/vanilla/blasting/";

    public static int ID = 0;

    public static List<FurnaceRecipe> furnaceRecipeList =
            new LinkedList<>();

    public FurnaceProvider(DataGenerator generator) {
        super(generator);
    }

    public static void addSmelting(
            @Nonnull ItemStack input,
            @Nonnull ItemStack output,
            float xp
    ) {
        furnaceRecipeList.add(
                new FurnaceRecipe(input, output, xp)
        );
    }

    @Override
    protected void buildCraftingRecipes(
            Consumer<FinishedRecipe> consumer
    ) {
        FurnaceRecipes.recipe();

        furnaceRecipeList =
                new ArrayList<>(furnaceRecipeList);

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
                            outputStack.getItem(),
                            furnaceRecipe.getXp(),
                            200
                    )
                    .unlockedBy(
                            "any",
                            new InventoryChangeTrigger.TriggerInstance(
                                    ANY,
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
                IInputHandler inputHandler =
                        Recipes.inputFactory;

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
                                outputStack.getItem(),
                                furnaceRecipe.getXp(),
                                100
                        )
                        .unlockedBy(
                                "any",
                                new InventoryChangeTrigger.TriggerInstance(
                                        ANY,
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

        IInputHandler inputHandler =
                Recipes.inputFactory;

        Recipes.recipes.addRecipe(
                "furnace_test",
                new BaseMachineRecipe(
                        new Input(
                                inputHandler.getInput(
                                        Items.RAW_COPPER
                                )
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
                                inputHandler.getInput(
                                        Items.RAW_IRON
                                )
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
                                inputHandler.getInput(
                                        Items.RAW_GOLD
                                )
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
