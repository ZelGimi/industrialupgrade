package com.denfop.api.recipe;

import com.denfop.Constants;
import com.denfop.api.Recipes;
import com.denfop.recipe.DataRecipe;
import com.google.common.base.Suppliers;
import java.util.function.Supplier;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public class IndustrialRecipe implements DataRecipe<NonInventory> {
    public static IndustrialRecipe EMPTY = new IndustrialRecipe("", false, null,null);
    private final String recipeName;
    private final Supplier<RecipeParts> recipes;
    private final CommonSerializer.RecipeData data;
    private final boolean isFluid;

    public IndustrialRecipe(String recipeName, boolean isFluid, BaseMachineRecipe recipe, BaseFluidMachineRecipe fluidRecipe) {
        this.recipeName = recipeName;
        this.isFluid = isFluid;
        this.recipes = () -> new RecipeParts(recipe, fluidRecipe);
        this.data = null;
    }

    IndustrialRecipe(CommonSerializer.RecipeData data) {
        this.recipeName = data.type();
        this.isFluid = data.isFluid();
        this.recipes = Suppliers.memoize(data::createRecipes);
        this.data = data;
    }

    CommonSerializer.RecipeData recipeData() {
        return data != null ? data : CommonSerializer.RecipeData.fromRecipes(this);
    }

    record RecipeParts(BaseMachineRecipe items, BaseFluidMachineRecipe fluids) {
    }

    public boolean isFluid() {
        return isFluid;
    }

    public BaseMachineRecipe getRecipe() {
        return recipes.get().items();
    }

    public BaseFluidMachineRecipe getFluidRecipe() {
        return recipes.get().fluids();
    }

    public String getRecipeName() {
        return recipeName;
    }
    public String getName(){
        String recipeName = this.recipeName;
        recipeName = recipeName.substring(Constants.MOD_ID.length()+1);
        return  recipeName;
    }


    @Override
    public RecipeSerializer<IndustrialRecipe> getSerializer() {
        String recipeName = this.recipeName;
        recipeName = recipeName.substring(Constants.MOD_ID.length()+1);

        IBaseRecipe baseRecipe = Recipes.recipes.getRecipe(recipeName);
        if (baseRecipe == null)
            baseRecipe =    Recipes.recipes.getRecipeFluid().getRecipeFromName(recipeName);
        return baseRecipe.getSerializer();
    }

    @Override
    public RecipeType<IndustrialRecipe> getType() {
        String recipeName = this.recipeName;
        recipeName = recipeName.substring(Constants.MOD_ID.length()+1);

        IBaseRecipe baseRecipe = Recipes.recipes.getRecipe(recipeName);
        if (baseRecipe == null)
            baseRecipe =  Recipes.recipes.getRecipeFluid().getRecipeFromName(recipeName);

        return baseRecipe.getType() ;
    }


}

