package com.denfop.recipe.universalrecipe;

import com.denfop.register.Register;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public class CropDefinitionRecipe implements Recipe<CraftingInput> {
    private final com.google.gson.JsonObject definition;

    public CropDefinitionRecipe(com.google.gson.JsonObject definition) {
        this.definition = definition.deepCopy();
    }

    public com.google.gson.JsonObject definition() {
        return definition.deepCopy();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean matches(CraftingInput inv, Level world) {
        return false;
    }

    @Override
    public ItemStack assemble(CraftingInput container, HolderLookup.Provider provider) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider provider) {
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Register.RECIPE_SERIALIZER_CROP_DEFINITION.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Register.CROP_DEFINITION_RECIPE.get();
    }
}
