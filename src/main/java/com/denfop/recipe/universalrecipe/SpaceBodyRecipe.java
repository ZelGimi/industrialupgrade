package com.denfop.recipe.universalrecipe;

import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.DataRecipe;
import com.denfop.register.Register;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;

public class SpaceBodyRecipe implements DataRecipe<CraftingInput> {


    public final String bodyName;
    public final Integer percent;
    public final Integer chance;
    public final String roverType;
    public final String operationType;
    public final List<IInputItemStack> input;

    public SpaceBodyRecipe(String bodyName, Integer percent, Integer chance, String roverType, String operationType, List<IInputItemStack> input) {
        this.bodyName = bodyName;
        this.percent = percent;
        this.chance = chance;
        this.roverType = roverType;
        this.operationType = operationType;
        this.input = input;
    }


    @Override
    public RecipeSerializer<SpaceBodyRecipe> getSerializer() {
        return Register.RECIPE_SERIALIZER_BODY_RECIPE.get();
    }

    @Override
    public RecipeType<SpaceBodyRecipe> getType() {
        return Register.BODY_RECIPE.get();
    }


    public String typeRover() {
        return roverType;
    }

    public String typeOperation() {
        return operationType;
    }

    public String bodyName() {
        return bodyName;
    }

    public Integer chance() {
        return chance;
    }

    public Integer percent() {
        return percent;
    }

    public List<IInputItemStack> getInputs() {
        return input;
    }
}
