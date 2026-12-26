package com.denfop.recipe;

import com.denfop.serialization.StackNbt;


import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.utils.ModUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;

public class InputItemStack implements IInputItemStack {
    public static InputItemStack EMPTY = new InputItemStack(ItemStack.EMPTY, 1, true);
    public final ItemStack input;
    public int amount;

    public InputItemStack(CompoundTag compoundTag, HolderLookup.Provider provider) {
        boolean exist = compoundTag.getBooleanOr("exist", false);
        if (exist) {
            this.input = StackNbt.readItem(provider, compoundTag.getCompoundOrEmpty("input"));
            this.amount = compoundTag.getIntOr("amount", 0);
        } else {
            this.input = ItemStack.EMPTY;
            this.amount = 1;
        }
    }

    public InputItemStack(ItemStack input) {
        this(input, ModUtils.getSize(input));
    }

    public InputItemStack(ItemStack input, int amount) {
        this.input = input.copy();
        this.amount = amount;
    }

    InputItemStack(ItemStack input, int amount, boolean f) {
        this.input = input.copy();
        this.amount = amount;
    }

    public static IInputItemStack create(CompoundTag tag, HolderLookup.Provider provider) {
        byte id = tag.getByteOr("id", (byte) 0);
        if (id == 0)
            return new InputItemStack(tag, provider);
        if (id == 1)
            return new InputOreDict(tag);
        return new InputFluidStack(tag, provider);
    }
    @Override
    public boolean matches(IInputItemStack subject) {
        if (subject instanceof InputItemStack inputItemStack)
            return ModUtils.checkItemEquality(inputItemStack.input, this.input);
        if (subject instanceof InputOreDict inputOreDict)
            if (!inputOreDict.getInputs().isEmpty()) {
                return this.matches(inputOreDict.getInputs().get(0));
            } else
                return this.input.is(inputOreDict.getTag());
        return false;
    }
    @Override
    public void growAmount(final int col) {
        this.amount++;
        this.input.setCount(amount);
    }

    public boolean matches(ItemStack subject) {
        if (subject.getItem() != this.input.getItem()) {
            return false;
        }

        var level = DataComponentsInit.LEVEL_MICROCHIP.get();
        if (this.input.get(level) == null && subject.get(level) != null) {
            ItemStack comparable = subject.copy();
            comparable.remove(level);
            return ModUtils.checkItemEquality(this.input, comparable);
        }

        return ModUtils.checkItemEquality(this.input, subject);
    }

    public int getAmount() {
        return this.amount;
    }

    public List<ItemStack> getInputs() {
        return Collections.singletonList(ModUtils.setSize(this.input, this.getAmount()));
    }

    @Override
    public boolean hasTag() {
        return false;
    }

    @Override
    public TagKey<Item> getTag() {
        return null;
    }

    public String toString() {
        return "RInputItemStack<" + ModUtils.setSize(this.input, this.amount) + ">";
    }

    public boolean equals(Object obj) {
        InputItemStack other;
        return obj != null && this.getClass() == obj.getClass() && this.matches(
                (other = (InputItemStack) obj).input
        ) && other.amount == this.amount;
    }
    boolean isToFluid = false;

    public boolean isToFluid() {
        return isToFluid;
    }


    public IInputItemStack setToFluid(boolean toFluid) {
        isToFluid = toFluid;
        return this;
    }
    @Override
    public CompoundTag writeNBT(HolderLookup.Provider provider) {
        CompoundTag compoundTag = new CompoundTag();
        compoundTag.putByte("id", (byte) 0);
        compoundTag.putBoolean("exist", input != null && !input.isEmpty());
        if (input != null && !input.isEmpty()) {
            compoundTag.putInt("amount", amount);
            compoundTag.put("input", StackNbt.writeItem(input, provider, new CompoundTag()));
        }
        return compoundTag;
    }
}
