package com.denfop.blockentity.base;


import net.minecraft.world.item.ItemStack;

public interface IIsMolecular {

    int getMode();

    ItemStack getItemStack();

    BlockEntityBase getEntityBlock();

    default ItemStack getRenderItemStack() {
        return getItemStack();
    }

}
