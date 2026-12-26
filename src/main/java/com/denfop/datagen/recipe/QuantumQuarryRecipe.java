package com.denfop.datagen.recipe;

import com.denfop.IUCore;
import com.denfop.api.Recipes;
import com.denfop.api.recipe.BaseMachineRecipe;
import com.denfop.api.recipe.Input;
import com.denfop.api.recipe.RecipeOutput;
import com.denfop.recipe.IInputHandler;
import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputItemStack;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;

public final class QuantumQuarryRecipe {

    private static String QUARRY = "quantum_quarry";

    private static final String FURNACE = "quantum_quarry_furnace";
    private static final String MACERATOR = "quantum_quarry_macerator";
    private static final String COMB_MACERATOR = "quantum_quarry_comb_macerator";
    private static final String POLISHER = "quantum_quarry_polisher";
    private static final String SEPARATOR = "quantum_quarry_separator";


    private QuantumQuarryRecipe() {
    }


    public static void init() {

        IUCore.LOGGER.info(
                "[QuantumQuarry] Starting recipe generation..."
        );


        Set<String> uniqueTags = new LinkedHashSet<>();

        addTag(uniqueTags, "c:raw_materials/mikhail");
        addTag(uniqueTags, "c:raw_materials/aluminium");
        addTag(uniqueTags, "c:raw_materials/vanadium");
        addTag(uniqueTags, "c:raw_materials/tungsten");
        addTag(uniqueTags, "c:raw_materials/cobalt");
        addTag(uniqueTags, "c:raw_materials/magnesium");
        addTag(uniqueTags, "c:raw_materials/nickel");
        addTag(uniqueTags, "c:raw_materials/platinum");
        addTag(uniqueTags, "c:raw_materials/titanium");
        addTag(uniqueTags, "c:raw_materials/chromium");
        addTag(uniqueTags, "c:raw_materials/spinel");
        addTag(uniqueTags, "c:raw_materials/silver");
        addTag(uniqueTags, "c:raw_materials/zinc");
        addTag(uniqueTags, "c:raw_materials/manganese");
        addTag(uniqueTags, "c:raw_materials/iridium");
        addTag(uniqueTags, "c:raw_materials/germanium");
        addTag(uniqueTags, "c:raw_materials/osmium");
        addTag(uniqueTags, "c:raw_materials/tantalum");
        addTag(uniqueTags, "c:raw_materials/cadmium");
        addTag(uniqueTags, "c:raw_materials/arsenic");
        addTag(uniqueTags, "c:raw_materials/barium");
        addTag(uniqueTags, "c:raw_materials/bismuth");
        addTag(uniqueTags, "c:raw_materials/gadolinium");
        addTag(uniqueTags, "c:raw_materials/gallium");
        addTag(uniqueTags, "c:raw_materials/hafnium");
        addTag(uniqueTags, "c:raw_materials/yttrium");
        addTag(uniqueTags, "c:raw_materials/molybdenum");
        addTag(uniqueTags, "c:raw_materials/neodymium");
        addTag(uniqueTags, "c:raw_materials/niobium");
        addTag(uniqueTags, "c:raw_materials/palladium");
        addTag(uniqueTags, "c:raw_materials/polonium");
        addTag(uniqueTags, "c:raw_materials/strontium");
        addTag(uniqueTags, "c:raw_materials/thallium");
        addTag(uniqueTags, "c:raw_materials/zirconium");
        addTag(uniqueTags, "c:raw_materials/tin");
        addTag(uniqueTags, "c:raw_materials/lead");

        addTag(uniqueTags, "c:ores/fluorapatite");
        addTag(uniqueTags, "c:ores/nepheline");
        addTag(uniqueTags, "c:ores/calciumphosphate");
        addTag(uniqueTags, "c:ores/sodiumphosphate");
        addTag(uniqueTags, "c:ores/potassiumphosphate");

        addTag(uniqueTags, "c:gems/ruby");
        addTag(uniqueTags, "c:gems/sapphire");
        addTag(uniqueTags, "c:gems/topaz");

        addTag(uniqueTags, "c:raw_materials/copper");
        addTag(uniqueTags, "c:raw_materials/iron");
        addTag(uniqueTags, "c:gems/diamond");
        addTag(uniqueTags, "c:gems/emerald");
        addTag(uniqueTags, "c:raw_materials/gold");

        addTag(uniqueTags, "c:dusts/redstone");




        IUCore.LOGGER.info(
                "[QuantumQuarry] Unique quarry tags: {}",
                uniqueTags.size()
        );


        for (String quarryItem : uniqueTags) {





            addQuarryRecipe(
                    quarryItem
            );
        }


        addQuarryRecipe(
                new ItemStack(Items.COAL)
        );
        addQuarryRecipe(
                new ItemStack(Items.QUARTZ)
        );
        addQuarryRecipe(
                new ItemStack(Items.LAPIS_LAZULI)
        );

        generateDerivedRecipes();
        uniqueTags.clear();

        addTag(uniqueTags, "c:ingots/mikhail");
        addTag(uniqueTags, "c:ingots/aluminium");
        addTag(uniqueTags, "c:ingots/vanadium");
        addTag(uniqueTags, "c:ingots/tungsten");
        addTag(uniqueTags, "c:ingots/cobalt");
        addTag(uniqueTags, "c:ingots/magnesium");
        addTag(uniqueTags, "c:ingots/nickel");
        addTag(uniqueTags, "c:ingots/platinum");
        addTag(uniqueTags, "c:ingots/titanium");
        addTag(uniqueTags, "c:ingots/chromium");
        addTag(uniqueTags, "c:ingots/spinel");
        addTag(uniqueTags, "c:ingots/silver");
        addTag(uniqueTags, "c:ingots/zinc");
        addTag(uniqueTags, "c:ingots/manganese");
        addTag(uniqueTags, "c:ingots/iridium");
        addTag(uniqueTags, "c:ingots/germanium");
        addTag(uniqueTags, "c:ingots/osmium");
        addTag(uniqueTags, "c:ingots/tantalum");
        addTag(uniqueTags, "c:ingots/cadmium");
        addTag(uniqueTags, "c:ingots/arsenic");
        addTag(uniqueTags, "c:ingots/barium");
        addTag(uniqueTags, "c:ingots/bismuth");
        addTag(uniqueTags, "c:ingots/gadolinium");
        addTag(uniqueTags, "c:ingots/gallium");
        addTag(uniqueTags, "c:ingots/hafnium");
        addTag(uniqueTags, "c:ingots/yttrium");
        addTag(uniqueTags, "c:ingots/molybdenum");
        addTag(uniqueTags, "c:ingots/neodymium");
        addTag(uniqueTags, "c:ingots/niobium");
        addTag(uniqueTags, "c:ingots/palladium");
        addTag(uniqueTags, "c:ingots/polonium");
        addTag(uniqueTags, "c:ingots/strontium");
        addTag(uniqueTags, "c:ingots/thallium");
        addTag(uniqueTags, "c:ingots/zirconium");
        addTag(uniqueTags, "c:ingots/tin");
        addTag(uniqueTags, "c:ingots/lead");

        addTag(uniqueTags, "c:ores/fluorapatite");
        addTag(uniqueTags, "c:ores/nepheline");
        addTag(uniqueTags, "c:ores/calciumphosphate");
        addTag(uniqueTags, "c:ores/sodiumphosphate");
        addTag(uniqueTags, "c:ores/potassiumphosphate");

        addTag(uniqueTags, "c:gems/ruby");
        addTag(uniqueTags, "c:gems/sapphire");
        addTag(uniqueTags, "c:gems/topaz");

        addTag(uniqueTags, "c:ingots/copper");
        addTag(uniqueTags, "c:ingots/iron");
        addTag(uniqueTags, "c:gems/diamond");
        addTag(uniqueTags, "c:gems/emerald");
        addTag(uniqueTags, "c:ingots/gold");

        addTag(uniqueTags, "c:dusts/redstone");

        QUARRY = FURNACE;
        for (String quarryItem : uniqueTags) {





            addQuarryRecipe(
                    quarryItem
            );
        }
        addQuarryRecipe(
                new ItemStack(Items.COAL)
        );
        addQuarryRecipe(
                new ItemStack(Items.QUARTZ)
        );
        addQuarryRecipe(
                new ItemStack(Items.LAPIS_LAZULI)
        );
        IUCore.LOGGER.info(
                "[QuantumQuarry] Recipe generation finished."
        );
    }

    private static void addTag(
            Set<String> tags,
            String id
    ) {
        tags.add(id);
    }

    private static void addQuarryRecipe(
            String tag
    ) {

        IInputHandler input = Recipes.inputFactory;

        Recipes.recipes.addRecipe(
                QUARRY,
                new BaseMachineRecipe(
                        new Input(
                                input.getInput(tag)
                        ),
                        new RecipeOutput(
                                null,
                                input.getInput(tag)
                        )
                )
        );
    }
    private static void addQuarryRecipe(
            ItemStack tag
    ) {

        IInputHandler input = Recipes.inputFactory;

        Recipes.recipes.addRecipe(
                QUARRY,
                new BaseMachineRecipe(
                        new Input(
                                input.getInput(tag)
                        ),
                        new RecipeOutput(
                                null,
                                input.getInput(tag)
                        )
                )
        );
    }


    private static void generateDerivedRecipes() {


        List<BaseMachineRecipe> quarryRecipes =
                Recipes.recipes
                        .getAllRecipes()
                        .getOrDefault(
                                QUARRY,
                                List.of()
                        );

        IUCore.LOGGER.info(
                "[QuantumQuarry] Base recipes: {}",
                quarryRecipes.size()
        );

        for (BaseMachineRecipe quarryRecipe : quarryRecipes) {


            copyMachineRecipe(
                    MACERATOR,
                    "macerator",
                    quarryRecipe.output.inputs.get(0)
            );



            copyMachineRecipe(
                    COMB_MACERATOR,
                    "comb_macerator",
                    quarryRecipe.output.inputs.get(0)
            );

            copyMachineRecipe(
                    POLISHER,
                    "laser",
                    quarryRecipe.output.inputs.get(0)
            );


            copyMachineRecipe(
                    SEPARATOR,
                    "handlerho",
                    quarryRecipe.output.inputs.get(0)
            );


        }
    }


    private static void copyMachineRecipe(
            String targetType,
            String sourceType,
            IInputItemStack inputStack
    ) {

        BaseMachineRecipe source =
                Recipes.recipes.getRecipeOutput(
                        sourceType,
                        false,
                        inputStack
                );
        IInputHandler input =
                Recipes.inputFactory;
        if (source == null
                || source.output == null) {
            Recipes.recipes.addRecipe(
                    targetType,
                    new BaseMachineRecipe(
                            new Input(
                                    input.getInput(
                                            inputStack
                                    )
                            ),
                            new RecipeOutput(null,inputStack)
                    )
            );
            return;
        }




        Recipes.recipes.addRecipe(
                targetType,
                new BaseMachineRecipe(
                        new Input(
                                input.getInput(
                                        inputStack
                                )
                        ),
                        source.output
                )
        );
    }


}