package com.denfop.recipe.universalrecipe;

import com.denfop.recipe.IInputItemStack;
import com.denfop.register.Register;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.List;

public class ColonyRecipe implements Recipe<CraftingInput> {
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
    public boolean matches(CraftingInput inv, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(
            CraftingInput container,
            HolderLookup.Provider registries
    ) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(
            HolderLookup.Provider registries
    ) {
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Register.RECIPE_SERIALIZER_COLONY_RECIPE.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Register.COLONY_RECIPE.get();
    }
}
