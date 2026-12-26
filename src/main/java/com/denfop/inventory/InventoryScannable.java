package com.denfop.inventory;

import com.denfop.api.Recipes;
import com.denfop.api.recipe.IBaseRecipe;
import com.denfop.blockentity.base.BlockEntityScanner;
import net.minecraft.world.item.ItemStack;

public class InventoryScannable extends Inventory {
    private final IBaseRecipe recipe;
    private final BlockEntityScanner tile;

    public InventoryScannable(BlockEntityScanner base1, int count) {
        super(base1, TypeItemSlot.INPUT, count);
        this.setStackSizeLimit(1);
        this.tile = base1;
        this.recipe = Recipes.recipes.getRecipe("replicator");
    }

    public boolean canPlaceItem(int index, ItemStack stack) {
        return !stack.isEmpty() && this.tile.state != BlockEntityScanner.State.COMPLETED
                && Recipes.recipes.getMap_recipe_managers_itemStack(this.recipe.getName()).contains(stack);
    }

    @Override
    public ItemStack set(final int index, final ItemStack content) {
        super.set(index, content);
        if (content.isEmpty()) {
            this.tile.recipe = null;
        } else {
            this.tile.recipe = Recipes.recipes.getRecipeOutput(this.recipe,
                    Recipes.recipes.getRecipeList(this.recipe.getName()), false, content);
            if (this.tile.recipe != null && this.tile.recipe.output != null
                    && !this.tile.recipe.output.items.isEmpty()) {
                this.tile.pattern = this.tile.recipe.output.items.get(0);
            } else {
                this.tile.pattern = ItemStack.EMPTY;
            }
        }
        return content;
    }
}
