package com.denfop.recipe;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public interface IInputItemStack {
    boolean matches(ItemStack var1);
    boolean matches(IInputItemStack var1);
    int getAmount();
    default void reload() {
    }
    List<ItemStack> getInputs();
    boolean isToFluid();
    boolean hasTag();
    IInputItemStack setToFluid(boolean toFluid);
    TagKey<Item> getTag();

    CompoundTag writeNBT();

    void growAmount(int count);
}
