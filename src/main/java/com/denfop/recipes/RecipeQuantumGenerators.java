package com.denfop.recipes;

import com.denfop.IUItem;
import com.denfop.api.Recipes;
import net.minecraft.world.item.ItemStack;
import com.denfop.blockentity.mechanism.BlockEntityGenerationMicrochip;

public class RecipeQuantumGenerators {
    public static void register() {
        var generators = OptionalRecipeItems.resolve("quantumgenerators",
                "qg/phsp_gen",
                "qg/nsp_gen",
                "qg/bsp_gen",
                "qg/adsp_gen",
                "qg/grasp_gen",
                "qg/kvsp_gen");
        if (generators.isEmpty()) return;

        Recipes.recipe.addRecipe(new ItemStack(generators.get(0)), new Object[]{
                "CBC", "BAB", "DBD",

                Character.valueOf('A'), ItemStackHelper.fromData(IUItem.blockpanel, 1, 7), Character.valueOf('B'), ItemStackHelper.fromData(
                IUItem.core,
                1,
                8
        ),
                Character.valueOf('C'), ItemStackHelper.fromData(IUItem.advQuantumtool), Character.valueOf('D'),
                BlockEntityGenerationMicrochip.getLevelCircuit(IUItem.circuitSpectral, 9)});
        Recipes.recipe.addRecipe(new ItemStack(generators.get(1)), new Object[]{" B ", "BAB", " B ",

                Character.valueOf('A'), new ItemStack(generators.get(0)), Character.valueOf('B'), ItemStackHelper.fromData(IUItem.core, 1, 9)});
        Recipes.recipe.addRecipe(new ItemStack(generators.get(2)), new Object[]{" B ", "BAB", " B ",

                Character.valueOf('A'), new ItemStack(generators.get(1)), Character.valueOf('B'), ItemStackHelper.fromData(IUItem.core, 1, 10)});
        Recipes.recipe.addRecipe(new ItemStack(generators.get(3)), new Object[]{" B ", "BAB", " B ",

                Character.valueOf('A'), new ItemStack(generators.get(2)), Character.valueOf('B'), ItemStackHelper.fromData(IUItem.core, 1, 11)});
        Recipes.recipe.addRecipe(new ItemStack(generators.get(4)), new Object[]{" B ", "BAB", " B ",

                Character.valueOf('A'), new ItemStack(generators.get(3)), Character.valueOf('B'), ItemStackHelper.fromData(IUItem.core, 1, 12)});
        Recipes.recipe.addRecipe(new ItemStack(generators.get(5)), new Object[]{" B ", "BAB", " B ",

                Character.valueOf('A'), new ItemStack(generators.get(4)), Character.valueOf('B'), ItemStackHelper.fromData(IUItem.core, 1, 13)});

    }

}
