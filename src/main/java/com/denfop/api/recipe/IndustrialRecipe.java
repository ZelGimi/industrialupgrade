package com.denfop.api.recipe;

import com.denfop.Constants;
import com.denfop.api.Recipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public class IndustrialRecipe implements Recipe<NonInventory> {
    public static IndustrialRecipe EMPTY = new IndustrialRecipe(null, "", false, null, null);
    private final ResourceLocation id;
    private final String recipeName;
    private final BaseMachineRecipe recipe;
    private final BaseFluidMachineRecipe fluidRecipe;
    private final boolean isFluid;

    public IndustrialRecipe(ResourceLocation id, String recipeName, boolean isFluid, BaseMachineRecipe recipe,
            BaseFluidMachineRecipe fluidRecipe) {
        this.id = id;
        this.recipeName = recipeName;
        this.isFluid = isFluid;
        this.recipe = recipe;
        this.fluidRecipe = fluidRecipe;
    }

    public boolean isFluid() {
        return isFluid;
    }

    public BaseMachineRecipe getRecipe() {
        return recipe;
    }

    public BaseFluidMachineRecipe getFluidRecipe() {
        return fluidRecipe;
    }

    public String getRecipeName() {
        return recipeName;
    }
    public String getName() {
        String recipeName = this.recipeName;
        recipeName = recipeName.substring(Constants.MOD_ID.length() + 1);
        return recipeName;
    }
    @Override
    public boolean matches(NonInventory pContainer, Level pLevel) {
        return false;
    }

    @Override
    public ItemStack assemble(NonInventory pContainer, RegistryAccess pRegistryAccess) {
        return null;
    }

    @Override
    public boolean canCraftInDimensions(int pWidth, int pHeight) {
        return false;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess pRegistryAccess) {
        return null;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        String recipeName = this.recipeName;
        recipeName = recipeName.substring(Constants.MOD_ID.length() + 1);

        IBaseRecipe baseRecipe = Recipes.recipes.getRecipe(recipeName);
        if (baseRecipe == null)
            baseRecipe = Recipes.recipes.getRecipeFluid().getRecipeFromName(recipeName);
        return baseRecipe.getSerializer();
    }

    @Override
    public RecipeType<?> getType() {
        String recipeName = this.recipeName;
        recipeName = recipeName.substring(Constants.MOD_ID.length() + 1);

        IBaseRecipe baseRecipe = Recipes.recipes.getRecipe(recipeName);
        if (baseRecipe == null)
            baseRecipe = Recipes.recipes.getRecipeFluid().getRecipeFromName(recipeName);

        return baseRecipe.getType();
    }
}
