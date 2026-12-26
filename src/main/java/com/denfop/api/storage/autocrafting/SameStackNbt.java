package com.denfop.api.storage.autocrafting;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

record SameStackNbt(ItemStack item, FluidStack fluid) {
    static SameStackNbt read(CompoundTag nbt, HolderLookup.Provider registries) {
        int amount = Math.max(1, nbt.getIntOr("count", 1));
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        ItemStack item = nbt.read("Item", ItemStack.OPTIONAL_CODEC, ops).orElse(ItemStack.EMPTY);
        FluidStack fluid = nbt.read("Fluid", FluidStack.OPTIONAL_CODEC, ops).orElse(FluidStack.EMPTY);
        if (!item.isEmpty()) {
            item.setCount(fluid.isEmpty() ? amount : 1);
        }
        if (!fluid.isEmpty()) {
            fluid.setAmount(amount);
        }
        return new SameStackNbt(item, fluid);
    }

    static CompoundTag write(ItemStack item, FluidStack fluid, int amount, HolderLookup.Provider registries) {
        CompoundTag nbt = new CompoundTag();
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        nbt.putInt("count", amount);
        if (!item.isEmpty()) {

            nbt.store("Item", ItemStack.CODEC, ops, item.copyWithCount(1));
        }
        if (!fluid.isEmpty()) {
            nbt.store("Fluid", FluidStack.CODEC, ops, fluid.copyWithAmount(amount));
        }
        return nbt;
    }
}
