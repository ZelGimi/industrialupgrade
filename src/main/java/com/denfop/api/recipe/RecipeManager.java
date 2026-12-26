package com.denfop.api.recipe;

import com.denfop.register.Register;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Objects;

public class RecipeManager implements IBaseRecipe {
    private final String name;
    private final int size;
    private final boolean consume;
    private final boolean require;
    private final boolean workbench;
    DeferredHolder<RecipeType<?>, RecipeType<IndustrialRecipe>> recipeType;
    DeferredHolder<RecipeSerializer<?>, RecipeSerializer<IndustrialRecipe>> serializer;
    public RecipeManager(String name, int size, boolean consume) {
        this.name = name;
        this.size = size;
        this.consume = consume;
        this.require = false;
        this.workbench = false;
        Register.registerCommonRecipe(this);
    }

    public RecipeManager(String name, int size, boolean consume, boolean require) {
        this.name = name;
        this.size = size;
        this.consume = consume;
        this.require = require;
        this.workbench = false;
        Register.registerCommonRecipe(this);
    }
    public RecipeManager(String name, int size, boolean consume, boolean require, boolean workbench, boolean isFluid) {
        this.name = name;
        this.size = size;
        this.consume = consume;
        this.require = require;
        this.workbench = workbench;
        Register.registerFluidRecipe(this);
    }
    public RecipeManager(String name, int size, boolean consume, boolean require, boolean workbench) {
        this.name = name;
        this.size = size;
        this.consume = consume;
        this.require = require;
        this.workbench = workbench;
        Register.registerCommonRecipe(this);
    }

    public void setRecipeType(DeferredHolder<RecipeType<?>, RecipeType<IndustrialRecipe>> recipeType) {
        this.recipeType = recipeType;
    }

    public void setSerializer(DeferredHolder<RecipeSerializer<?>, RecipeSerializer<IndustrialRecipe>> serializer) {
        this.serializer = serializer;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        RecipeManager that = (RecipeManager) o;
        return Objects.equals(name, that.name) && Objects.equals(recipeType, that.recipeType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, recipeType);
    }

    @Override
    public int getSize() {
        return this.size;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public boolean consume() {
        return this.consume;
    }

    @Override
    public boolean require() {
        return this.require;
    }

    @Override
    public boolean workbench() {
        return this.workbench;
    }

    @Override
    public RecipeType<IndustrialRecipe> getType() {
        return recipeType.get();
    }

    public DeferredHolder<RecipeType<?>, RecipeType<IndustrialRecipe>> getRecipeType() {
        return recipeType;
    }
    public DeferredHolder<RecipeSerializer<?>, RecipeSerializer<IndustrialRecipe>> getSerializerType() {
        return serializer;
    }
    @Override
    public RecipeSerializer<IndustrialRecipe> getSerializer() {
        return serializer.get();
    }
}
