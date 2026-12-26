package com.denfop.recipe;


import com.denfop.IUCore;
import com.denfop.api.transfer.FluidContainerAccess;
import com.denfop.componets.Fluids;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.*;

public class InputFluidStack implements IInputItemStack {

    private static volatile FluidHandlerInfo fluidHandlerInfo;

    static {
        fluidHandlerInfo = new FluidHandlerInfo(Collections.emptyList());
    }

    private final Fluid fluid;
    private final int amount;
    private final DataComponentPatch components;


    public InputFluidStack(Fluid fluid) {
        this(fluid, 1000);
    }

    public InputFluidStack(FluidStack fluid) {
        this(fluid.getFluid(), fluid.getAmount(), fluid.getComponentsPatch());
    }

    public InputFluidStack(Fluid fluid, int amount) {
        this(fluid, amount, DataComponentPatch.EMPTY);
    }

    private InputFluidStack(Fluid fluid, int amount, DataComponentPatch components) {
        this.fluid = fluid;
        this.amount = amount;
        this.components = components;
    }

    public InputFluidStack(CompoundTag compoundTag, HolderLookup.Provider provider) {
        boolean exist = compoundTag.getBooleanOr("exist", false);
        if (exist) {
            Identifier fluidId = Identifier.parse(compoundTag.getStringOr("Fluid", ""));
            this.fluid = BuiltInRegistries.FLUID.getValue(fluidId);
            this.amount = compoundTag.getIntOr("Amount", 0);
            this.components = compoundTag.read("Components", DataComponentPatch.CODEC,
                    provider.createSerializationContext(NbtOps.INSTANCE)).orElse(DataComponentPatch.EMPTY);
        } else {
            this.fluid = Fluids.EMPTY;
            this.amount = 1;
            this.components = DataComponentPatch.EMPTY;
        }
    }
    @Override
    public boolean matches(IInputItemStack var1) {
        return equals(var1);
    }
    public static List<ItemStack> getFluidContainer(Fluid fluid) {
        FluidHandlerInfo info = fluidHandlerInfo;

        if (info.items.isEmpty()) {
            synchronized (InputFluidStack.class) {
                info = fluidHandlerInfo;

                if (info.items.isEmpty()) {
                    ArrayList<ItemStack> emptyContainers = new ArrayList<>();

                    for (Item item : BuiltInRegistries.ITEM) {
                        try {
                            FluidContainerAccess access = FluidContainerAccess.of(new ItemStack(item));
                            if (access == null) continue;

                            try (Transaction transaction = Transaction.openRoot()) {
                                access.drain(resource -> true, Integer.MAX_VALUE, transaction);
                                transaction.commit();
                            }

                            ItemStack empty = access.result();
                            if (!empty.isEmpty() && FluidContainerAccess.previewDrain(empty, Integer.MAX_VALUE).isEmpty()) {
                                addUnique(emptyContainers, empty);
                            }
                        } catch (ClassCastException exception) {
                            IUCore.LOGGER.debug("Skipping invalid fluid container capability for {}",
                                    BuiltInRegistries.ITEM.getKey(item), exception);
                        }
                    }

                    info = new FluidHandlerInfo(
                            Collections.unmodifiableList(emptyContainers)
                    );

                    fluidHandlerInfo = info;
                }
            }
        }

        if (fluid == null) {
            ArrayList<ItemStack> result = new ArrayList<>();

            for (ItemStack stack : info.items) {
                result.add(stack.copy());
            }

            return result;
        }

        ArrayList<ItemStack> result = new ArrayList<>();

        FluidResource requested = FluidResource.of(fluid);
        if (requested.isEmpty()) return result;

        for (ItemStack emptyContainer : info.items) {
            try {
                FluidContainerAccess access = FluidContainerAccess.of(emptyContainer);
                if (access == null) continue;

                try (Transaction transaction = Transaction.openRoot()) {
                    if (access.fluids().insert(requested, Integer.MAX_VALUE, transaction) == 0) continue;
                    transaction.commit();
                }

                ItemStack filled = access.result();
                FluidStack drainable = FluidContainerAccess.previewDrain(filled, Integer.MAX_VALUE);
                if (!drainable.isEmpty() && drainable.getFluid() == fluid) {
                    addUnique(result, filled);
                }
            } catch (ClassCastException exception) {
                IUCore.LOGGER.debug("Skipping invalid fluid container capability for {}",
                        BuiltInRegistries.ITEM.getKey(emptyContainer.getItem()), exception);
            }
        }

        return result;
    }

    private static void addUnique(List<ItemStack> containers, ItemStack stack) {
        for (ItemStack existing : containers) {
            if (ItemStack.isSameItemSameComponents(existing, stack)) return;
        }
        containers.add(stack);
    }

    public FluidStack getFluid() {
        return new FluidStack(fluid, amount, components);
    }

    public boolean matches(ItemStack subject) {
        FluidStack contained = FluidContainerAccess.previewDrain(subject, Integer.MAX_VALUE);
        return contained.isEmpty() ? this.fluid == null
                : contained.getFluid() == this.fluid && contained.getAmount() >= this.amount
                    && (components.isEmpty() || FluidStack.isSameFluidSameComponents(contained, getFluid()));
    }

    public int getAmount() {
        return 1;
    }

    public List<ItemStack> getInputs() {
        return getFluidContainer(this.fluid);
    }

    @Override
    public boolean hasTag() {
        return false;
    }

    @Override
    public TagKey<Item> getTag() {
        return null;
    }


    @Override
    public void growAmount(int count) {

    }

    public boolean equals(Object obj) {
        InputFluidStack other;
        return obj != null && this.getClass() == obj.getClass() && (other = (InputFluidStack) obj).fluid == this.fluid
                && other.amount == this.amount && other.components.equals(this.components);
    }

    @Override
    public CompoundTag writeNBT(HolderLookup.Provider provider) {
        CompoundTag compoundTag = new CompoundTag();
        compoundTag.putByte("id", (byte) 2);
        compoundTag.putBoolean("exist", fluid != null && !fluid.equals(Fluids.EMPTY) && amount != 0);
        if (fluid != null && !fluid.equals(Fluids.EMPTY)) {
            Identifier fluidId = BuiltInRegistries.FLUID.getKey(fluid);
            if (fluidId != null) {
                compoundTag.putString("Fluid", fluidId.toString());
                compoundTag.putInt("Amount", amount);
                if (!components.isEmpty()) {
                    compoundTag.store("Components", DataComponentPatch.CODEC,
                            provider.createSerializationContext(NbtOps.INSTANCE), components);
                }
            }
        }
        return compoundTag;
    }

    boolean isToFluid = false;

    public boolean isToFluid() {
        return isToFluid;
    }


    public IInputItemStack setToFluid(boolean toFluid) {
        isToFluid = toFluid;
        return this;
    }


    private static class FluidHandlerInfo {

        final List<ItemStack> items;

        FluidHandlerInfo(List<ItemStack> items) {
            this.items = items;
        }

    }
}
