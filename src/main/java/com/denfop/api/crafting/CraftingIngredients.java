package com.denfop.api.crafting;

import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputOreDict;
import com.denfop.utils.ModUtils;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

import java.util.List;

public final class CraftingIngredients {
    private CraftingIngredients() {
    }

    public static Ingredient of(IInputItemStack input) {
        if (input instanceof InputOreDict) {
            return Ingredient.of(input.getTag());
        }

        List<ItemStack> stacks = input.getInputs();
        if (stacks.size() == 1) {
            ItemStack stack = stacks.get(0);
            if (!stack.isEmpty() && !stack.getComponents().isEmpty()) {
                ItemStack filtered = stack.copy();
                for (DataComponentType<?> type : stack.getComponents().keySet()) {
                    if (ModUtils.ignoredNbtKeys.contains(type)) {
                        filtered.remove(type);
                    }
                }

                if (!filtered.getComponents().isEmpty()) {
                    HolderSet<Item> holders = HolderSet.direct(stack.getItemHolder());
                    return new Ingredient(new DataComponentIngredient(holders,
                            DataComponentPredicate.allOf(filtered.getComponents()), false));
                }
            }
        }

        return Ingredient.of(stacks.toArray(new ItemStack[0]));
    }
}
