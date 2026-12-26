package com.denfop.recipe.universalrecipe;

import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.DataRecipe;
import com.denfop.register.Register;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;

public class ColonyRecipe implements DataRecipe<CraftingInput> {

    public final String bodyName;

    public final List<IInputItemStack> input;


    public final List<Integer> level;


    public ColonyRecipe(
            String bodyName,
            List<IInputItemStack> input,
            List<Integer> level
    ) {
        this.bodyName = bodyName;
        this.input = input;
        this.level = level;
    }

    public List<IInputItemStack> getInputs() {
        return input;
    }

    public List<Integer> getLevels() {
        return level;
    }

    public int getLevel(int index) {
        return level.get(index);
    }

    public IInputItemStack getInput(int index) {
        return input.get(index);
    }


    @Override
    public RecipeSerializer<ColonyRecipe> getSerializer() {
        return Register.RECIPE_SERIALIZER_COLONY_RECIPE.get();
    }

    @Override
    public RecipeType<ColonyRecipe> getType() {
        return Register.COLONY_RECIPE.get();
    }
}