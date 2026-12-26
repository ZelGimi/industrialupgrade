package com.denfop.api.recipe;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public final class NonInventory implements Container {
    public static final NonInventory INSTANCE = new NonInventory();

    private NonInventory() {
    }

    @Override
    public int getContainerSize() {
        return 0;
    }

    @Override
    public boolean isEmpty() {
        return true;
    }

    @Override
    public @NotNull
    ItemStack getItem(int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull
    ItemStack removeItem(int index, int count) {
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull
    ItemStack removeItemNoUpdate(int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return false;
    }

    @Override
    public void clearContent() {
    }
}
