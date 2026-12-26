package com.denfop.recipe.universalrecipe;

import com.denfop.register.Register;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public class CropDefinitionRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final com.google.gson.JsonObject definition;

    public CropDefinitionRecipe(ResourceLocation id, com.google.gson.JsonObject definition) {
        this.id = id;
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
    public boolean matches(Container inv, Level world) {
        return false;
    }

    @Override
    public ItemStack assemble(Container pContainer, RegistryAccess pRegistryAccess) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess pRegistryAccess) {
        return ItemStack.EMPTY;
    }

    @Override
    public ResourceLocation getId() {
        return id;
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
