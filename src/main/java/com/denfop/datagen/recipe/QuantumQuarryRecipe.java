package com.denfop.datagen.recipe;

import com.denfop.IUCore;
import com.denfop.api.Recipes;
import com.denfop.api.recipe.BaseMachineRecipe;
import com.denfop.api.recipe.Input;
import com.denfop.api.recipe.RecipeOutput;
import com.denfop.recipe.IInputHandler;
import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputItemStack;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class QuantumQuarryRecipe {
    private static String QUARRY =
            "quantum_quarry";

    private static final String FURNACE =
            "quantum_quarry_furnace";

    private static final String MACERATOR =
            "quantum_quarry_macerator";

    private static final String COMB_MACERATOR =
            "quantum_quarry_comb_macerator";

    private static final String POLISHER =
            "quantum_quarry_polisher";

    private static final String SEPARATOR =
            "quantum_quarry_separator";

    private QuantumQuarryRecipe() {
    }

    public static void init() {
        IUCore.LOGGER.info(
                "[QuantumQuarry] Starting recipe generation..."
        );

        Set<String> uniqueTags =
                new LinkedHashSet<>();

        addTag(
                uniqueTags,
                "forge:raw_materials/mikhail"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/aluminium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/vanadium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/tungsten"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/cobalt"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/magnesium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/nickel"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/platinum"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/titanium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/chromium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/spinel"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/silver"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/zinc"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/manganese"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/iridium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/germanium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/osmium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/tantalum"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/cadmium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/arsenic"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/barium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/bismuth"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/gadolinium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/gallium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/hafnium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/yttrium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/molybdenum"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/neodymium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/niobium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/palladium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/polonium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/strontium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/thallium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/zirconium"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/tin"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/lead"
        );

        addTag(
                uniqueTags,
                "forge:ores/fluorapatite"
        );

        addTag(
                uniqueTags,
                "forge:ores/nepheline"
        );

        addTag(
                uniqueTags,
                "forge:ores/calciumphosphate"
        );

        addTag(
                uniqueTags,
                "forge:ores/sodiumphosphate"
        );

        addTag(
                uniqueTags,
                "forge:ores/potassiumphosphate"
        );

        addTag(
                uniqueTags,
                "forge:gems/ruby"
        );

        addTag(
                uniqueTags,
                "forge:gems/sapphire"
        );

        addTag(
                uniqueTags,
                "forge:gems/topaz"
        );

        addTag(
                uniqueTags,
                "forge:gems/quartz"
        );

        addTag(
                uniqueTags,
                "forge:gems/lapis"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/copper"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/iron"
        );

        addTag(
                uniqueTags,
                "forge:gems/diamond"
        );

        addTag(
                uniqueTags,
                "forge:gems/emerald"
        );

        addTag(
                uniqueTags,
                "forge:raw_materials/gold"
        );

        addTag(
                uniqueTags,
                "forge:dusts/redstone"
        );

        addTag(
                uniqueTags,
                "minecraft:coals"
        );

        IUCore.LOGGER.info(
                "[QuantumQuarry] Unique quarry tags: {}",
                uniqueTags.size()
        );

        for (String quarryItem :
                uniqueTags) {
            addQuarryRecipe(
                    quarryItem
            );
        }

        generateDerivedRecipes();

        uniqueTags.clear();

        addTag(
                uniqueTags,
                "forge:ingots/mikhail"
        );

        addTag(
                uniqueTags,
                "forge:ingots/aluminium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/vanadium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/tungsten"
        );

        addTag(
                uniqueTags,
                "forge:ingots/cobalt"
        );

        addTag(
                uniqueTags,
                "forge:ingots/magnesium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/nickel"
        );

        addTag(
                uniqueTags,
                "forge:ingots/platinum"
        );

        addTag(
                uniqueTags,
                "forge:ingots/titanium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/chromium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/spinel"
        );

        addTag(
                uniqueTags,
                "forge:ingots/silver"
        );

        addTag(
                uniqueTags,
                "forge:ingots/zinc"
        );

        addTag(
                uniqueTags,
                "forge:ingots/manganese"
        );

        addTag(
                uniqueTags,
                "forge:ingots/iridium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/germanium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/osmium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/tantalum"
        );

        addTag(
                uniqueTags,
                "forge:ingots/cadmium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/arsenic"
        );

        addTag(
                uniqueTags,
                "forge:ingots/barium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/bismuth"
        );

        addTag(
                uniqueTags,
                "forge:ingots/gadolinium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/gallium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/hafnium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/yttrium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/molybdenum"
        );

        addTag(
                uniqueTags,
                "forge:ingots/neodymium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/niobium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/palladium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/polonium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/strontium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/thallium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/zirconium"
        );

        addTag(
                uniqueTags,
                "forge:ingots/tin"
        );

        addTag(
                uniqueTags,
                "forge:ingots/lead"
        );

        addTag(
                uniqueTags,
                "forge:ores/fluorapatite"
        );

        addTag(
                uniqueTags,
                "forge:ores/nepheline"
        );

        addTag(
                uniqueTags,
                "forge:ores/calciumphosphate"
        );

        addTag(
                uniqueTags,
                "forge:ores/sodiumphosphate"
        );

        addTag(
                uniqueTags,
                "forge:ores/potassiumphosphate"
        );

        addTag(
                uniqueTags,
                "forge:gems/ruby"
        );

        addTag(
                uniqueTags,
                "forge:gems/sapphire"
        );

        addTag(
                uniqueTags,
                "forge:gems/topaz"
        );

        addTag(
                uniqueTags,
                "forge:gems/quartz"
        );

        addTag(
                uniqueTags,
                "forge:gems/lapis"
        );

        addTag(
                uniqueTags,
                "forge:ingots/copper"
        );

        addTag(
                uniqueTags,
                "forge:ingots/iron"
        );

        addTag(
                uniqueTags,
                "forge:gems/diamond"
        );

        addTag(
                uniqueTags,
                "forge:gems/emerald"
        );

        addTag(
                uniqueTags,
                "forge:ingots/gold"
        );

        addTag(
                uniqueTags,
                "forge:dusts/redstone"
        );

        addTag(
                uniqueTags,
                "minecraft:coals"
        );

        QUARRY = FURNACE;

        for (String quarryItem :
                uniqueTags) {
            addQuarryRecipe(
                    quarryItem
            );
        }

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
        IInputHandler input =
                Recipes.inputFactory;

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
                                Collections.emptyList()
                        );

        IUCore.LOGGER.info(
                "[QuantumQuarry] Base recipes: {}",
                quarryRecipes.size()
        );

        for (BaseMachineRecipe quarryRecipe :
                quarryRecipes) {
            if (quarryRecipe == null
                    || quarryRecipe.output == null
                    || quarryRecipe.output.inputs == null
                    || quarryRecipe.output.inputs.isEmpty()) {
                continue;
            }

            IInputItemStack output =
                    quarryRecipe.output.inputs.get(0);

            if (output == null) {
                continue;
            }

            IInputItemStack inputStack = InputItemStack.create(
                    output.writeNBT()
            );

            copyMachineRecipe(
                    MACERATOR,
                    "macerator",
                    inputStack
            );

            copyMachineRecipe(
                    COMB_MACERATOR,
                    "comb_macerator",
                    InputItemStack.create(
                            output.writeNBT()
                    )
            );

            copyMachineRecipe(
                    POLISHER,
                    "laser",
                    InputItemStack.create(
                            output.writeNBT()
                    )
            );

            copyMachineRecipe(
                    SEPARATOR,
                    "handlerho",
                    InputItemStack.create(
                            output.writeNBT()
                    )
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
                            new RecipeOutput(
                                    null,
                                    inputStack
                            )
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
