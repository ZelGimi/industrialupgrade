package com.denfop.integration.jei.crops;

import com.denfop.api.crop.Crop;
import com.denfop.api.crop.CropNetwork;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class CropHandler {
    private static long loadedRevision = -1;
    private static final List<CropHandler> recipes = new ArrayList<>();
    public final Crop output;

    public CropHandler(
            Crop output
    ) {
        this.output = output;
    }

    public static List<CropHandler> getRecipes() {
        long revision = com.denfop.api.crop.CropRegistryData.revision();
        if (loadedRevision != revision || recipes.isEmpty()) {
            recipes.clear();
            initRecipes();
            loadedRevision = revision;
        }
        return List.copyOf(recipes);
    }

    public static CropHandler addRecipe(
            Crop output
    ) {
        CropHandler recipe = new CropHandler(output);
        if (recipes.contains(recipe)) {
            return null;
        }
        recipes.add(recipe);
        return recipe;
    }

    public static CropHandler getRecipe(ItemStack is) {
        if (is == null || is.isEmpty()) {
            return null;
        }
        var current = getRecipes();
        return current.isEmpty() ? null : current.get(0);
    }

    public static void initRecipes() {
        CropNetwork.instance.getCropMap().forEach((integer, crop) -> {
            if (crop.getId() != 3) {
                addRecipe(crop);
            }
        });
    }

    public ItemStack getInputs() {
        return output.getStack();
    }

    public Crop getOutput() {
        return output;
    }

    public ItemStack getOutputs() {
        return output.getDrop().isEmpty() ? ItemStack.EMPTY : output.getDrop().get(0);
    }
}
