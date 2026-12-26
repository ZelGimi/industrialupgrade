package com.denfop.api.recipe;

import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.RegistryObject;

public interface IBaseRecipe {
    int getSize();

    String getName();

    boolean consume();

    boolean require();

    boolean workbench();

    RecipeType<IndustrialRecipe> getType();

    RecipeSerializer<IndustrialRecipe> getSerializer();

    RegistryObject<RecipeType<IndustrialRecipe>> getRecipeType();

    RegistryObject<RecipeSerializer<IndustrialRecipe>> getSerializerType();
}
