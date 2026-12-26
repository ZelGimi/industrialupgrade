package com.denfop.api.recipe;

import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;

public interface IBaseRecipe {
    int getSize();

    String getName();

    boolean consume();

    boolean require();

    boolean workbench();

    RecipeType<IndustrialRecipe> getType();

    RecipeSerializer<IndustrialRecipe> getSerializer();

    DeferredHolder<RecipeType<?>, RecipeType<IndustrialRecipe>> getRecipeType();

    DeferredHolder<RecipeSerializer<?>, RecipeSerializer<IndustrialRecipe>> getSerializerType();
}
