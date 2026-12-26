package com.denfop.integration.jei.bee;

import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blocks.mechanism.BlockHiveEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class BeeHandler {
    private static long loadedRevision = -1;
    private static final List<BeeHandler> recipes = new ArrayList<>();
    private final ItemStack input;
    private final ItemStack output;

    public BeeHandler(ItemStack input, ItemStack output) {
        this.input = input;
        this.output = output;
    }

    public static List<BeeHandler> getRecipes() {
        long revision = com.denfop.api.bee.BeeRegistryData.revision();
        if (loadedRevision != revision || recipes.isEmpty()) {
            recipes.clear();
            initRecipes();
            loadedRevision = revision;
        }
        return List.copyOf(recipes);
    }

    public static BeeHandler addRecipe(
            ItemStack input, ItemStack output
    ) {
        BeeHandler recipe = new BeeHandler(input, output);
        if (recipes.contains(recipe)) {
            return null;
        }
        recipes.add(recipe);
        return recipe;
    }

    public static void initRecipes() {
        for (MultiBlockEntity container : BlockHiveEntity.values()) {
            var drops = container.getDummyTe().getSelfDrops(0, false);
            if (!drops.isEmpty())
                addRecipe(container.getDummyTe().getPickBlock(null, null), drops.get(0));
        }
    }

    public ItemStack getInput() {
        return input;
    }

    public ItemStack getOutput() {
        return output;
    }
}
