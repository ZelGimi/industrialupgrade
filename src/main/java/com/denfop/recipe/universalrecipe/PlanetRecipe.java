package com.denfop.recipe.universalrecipe;

import com.denfop.api.space.EnumLevels;
import com.denfop.api.space.EnumType;
import com.denfop.recipe.DataRecipe;
import com.denfop.register.Register;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public class PlanetRecipe implements DataRecipe<CraftingInput> {


    public String name;
    public String systemName;
    public String texturePath;
    public EnumLevels level = EnumLevels.FIVE;
    public String starName;
    public Integer temperature;
    public Boolean pressure;
    public Double distance;
    public EnumType type = EnumType.NEUTRAL;
    public Boolean oxygen;
    public Boolean colonies;
    public Integer angle;
    public Double time;
    public Double size;
    public Double rotation;

    public PlanetRecipe(String name, String systemName, String texturePath, EnumLevels level, String starName, Integer temperature, Boolean pressure, Double distance, EnumType type, Boolean oxygen, Boolean colonies, Integer angle, Double time, Double size, Double rotation) {
        this.name = name;
        this.systemName = systemName;
        this.texturePath = texturePath;
        this.level = level;
        this.starName = starName;
        this.temperature = temperature;
        this.pressure = pressure;
        this.distance = distance;
        this.type = type;
        this.oxygen = oxygen;
        this.colonies = colonies;
        this.angle = angle;
        this.time = time;
        this.size = size;
        this.rotation = rotation;
    }


    @Override
    public RecipeSerializer<PlanetRecipe> getSerializer() {
        return Register.RECIPE_SERIALIZER_PLANET_RECIPE.get();
    }

    @Override
    public RecipeType<PlanetRecipe> getType() {
        return Register.PLANET_RECIPE.get();
    }


}
