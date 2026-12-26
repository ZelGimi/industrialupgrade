package com.denfop.recipe.universalrecipe;

import com.denfop.recipe.DataRecipe;
import com.denfop.register.Register;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public class SystemRecipe implements DataRecipe<CraftingInput> {


    private String name;
    public Integer distance;

    public SystemRecipe(String name, Integer distance) {
        this.name = name;
        this.distance = distance;
    }


    @Override
    public RecipeSerializer<SystemRecipe> getSerializer() {
        return Register.RECIPE_SERIALIZER_SYSTEM_RECIPE.get();
    }

    @Override
    public RecipeType<SystemRecipe> getType() {
        return Register.SYSTEM_RECIPE.get();
    }

    public String getName() {
        return this.name;
    }

    public Integer getDistanceFromStar() {
        return this.distance;
    }
}
