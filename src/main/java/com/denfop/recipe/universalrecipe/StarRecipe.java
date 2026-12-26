package com.denfop.recipe.universalrecipe;

import com.denfop.recipe.DataRecipe;
import com.denfop.register.Register;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public class StarRecipe implements DataRecipe<CraftingInput> {


    public String name;
    public String systemName;
    public String texturePath;
    public Integer angle;
    public Double size;

    public StarRecipe(String name, String systemName, String texturePath, Integer angle, Double size) {
        this.name = name;
        this.systemName = systemName;
        this.texturePath = texturePath;
        this.angle = angle;
        this.size = size;
    }


    @Override
    public RecipeSerializer<StarRecipe> getSerializer() {
        return Register.RECIPE_SERIALIZER_STAR_RECIPE.get();
    }

    @Override
    public RecipeType<StarRecipe> getType() {
        return Register.STAR_RECIPE.get();
    }


}
