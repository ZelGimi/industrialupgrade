package com.denfop.datagen.furnace;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.packs.VanillaRecipeProvider;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.LinkedList;
import java.util.List;

public class FurnaceProvider extends VanillaRecipeProvider {
    public static List<FurnaceRecipe> furnaceRecipeList = new LinkedList<>();

    public FurnaceProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    public static void addSmelting(@Nonnull ItemStack input, @Nonnull ItemStack output, float xp) {
        furnaceRecipeList.add(new FurnaceRecipe(input, output, xp));
    }

}
