package com.denfop.recipe;

import net.minecraft.core.HolderLookup;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.util.List;

public final class RecipeStacks {
    private RecipeStacks() {
    }

    public static ContextMap context(HolderLookup.Provider registries) {
        return new ContextMap.Builder()
                .withParameter(SlotDisplayContext.REGISTRIES, registries)
                .create(SlotDisplayContext.CONTEXT);
    }

    public static List<ItemStack> choices(Ingredient ingredient, ContextMap context) {
        List<ItemStack> displayed = ingredient.display().resolveForStacks(context);
        return displayed.isEmpty() ? ingredient.items().map(ItemStack::new).toList() : displayed;
    }

    public static List<ItemStack> results(Recipe<?> recipe, ContextMap context) {
        return recipe.display().stream()
                .flatMap(display -> display.result().resolveForStacks(context).stream())
                .filter(stack -> !stack.isEmpty())
                .toList();
    }
}
