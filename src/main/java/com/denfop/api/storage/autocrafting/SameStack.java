package com.denfop.api.storage.autocrafting;

import com.denfop.utils.ModUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.util.Objects;

public class SameStack {
    public static CompoundTag EMPTY = new CompoundTag();
    public String key = "";
    private ItemStack stack = ItemStack.EMPTY;
    private FluidStack fluidStack = FluidStack.EMPTY;

    public SameStack() {
    }

    public SameStack(ItemStack stack) {
        this.stack = stack.copy();
    }

    public SameStack(FluidStack stack) {
        this.fluidStack = stack.copy();
    }

    public static SameStack readFromNBT(CompoundTag nbt) {
        SameStack sameStack = new SameStack();

        if (nbt.contains("Item")) {
            sameStack.stack = ItemStack.of(nbt.getCompound("Item"));
        }
        if (nbt.contains("Fluid")) {
            sameStack.fluidStack = FluidStack.loadFluidStackFromNBT(nbt.getCompound("Fluid"));
        }
        int amount = nbt.getInt("count");
        if (sameStack.isItem()) {
            if (!sameStack.isFluid())
                sameStack.stack.setCount(amount);
            else
                sameStack.stack.setCount(1);
        }
        if (sameStack.isFluid()) {
            sameStack.fluidStack.setAmount(amount);
        }
        return sameStack;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof SameStack other))
            return false;
        if (isItem() && !isFluid() && other.isItem() && !other.isFluid())
            return stack.getItem() == other.stack.getItem() && itemTagsEqual(stack.getTag(), other.stack.getTag());
        if (isFluid() && !isItem() && other.isFluid() && !other.isItem())
            return fluidStack.getFluid() == other.fluidStack.getFluid() && exactTagsEqual(fluidStack.getTag(),
                    other.fluidStack.getTag());
        return false;
    }

    public ItemStack getStack() {
        return stack;
    }

    public void setStack(ItemStack stack) {
        this.key = "";
        this.stack = stack.copy();
    }

    public FluidStack getFluidStack() {
        return fluidStack;
    }

    public void setFluidStack(FluidStack fluidStack) {
        this.key = "";
        this.fluidStack = fluidStack.copy();
    }

    @Override
    public int hashCode() {
        if (isItem())
            return Objects.hash(stack.getItem(), itemTagHash(stack.getTag()));
        return Objects.hash(fluidStack.getFluid(), exactTagHash(fluidStack.getTag()));
    }

    public static boolean itemTagsEqual(CompoundTag a, CompoundTag b) {
        if (a == b)
            return true;
        if (a != null)
            for (String k : a.getAllKeys()) {
                if (!ModUtils.ignoredNbtKeys.contains(k) && (b == null || !Objects.equals(a.get(k), b.get(k))))
                    return false;
            }
        if (b != null)
            for (String k : b.getAllKeys()) {
                if (!ModUtils.ignoredNbtKeys.contains(k) && (a == null || !Objects.equals(b.get(k), a.get(k))))
                    return false;
            }
        return true;
    }

    public static int itemTagHash(CompoundTag tag) {
        int hash = 0;
        if (tag != null)
            for (String k : tag.getAllKeys()) {
                if (!ModUtils.ignoredNbtKeys.contains(k))
                    hash += k.hashCode() ^ Objects.hashCode(tag.get(k));
            }
        return hash;
    }

    public static boolean exactTagsEqual(CompoundTag a, CompoundTag b) {
        return (a == null || a.isEmpty()) ? b == null || b.isEmpty() : a.equals(b);
    }

    public static int exactTagHash(CompoundTag tag) {
        return tag == null || tag.isEmpty() ? 0 : tag.hashCode();
    }

    public boolean isCorrect(FluidStack stack) {
        return stack != null && !stack.isEmpty() && isFluid() && fluidStack.getFluid() == stack.getFluid()
                && exactTagsEqual(fluidStack.getTag(), stack.getTag());
    }

    public boolean isCorrect(ItemStack stack) {
        return stack != null && !stack.isEmpty() && isItem() && this.stack.getItem() == stack.getItem()
                && itemTagsEqual(this.stack.getTag(), stack.getTag());
    }

    public CompoundTag getTag() {
        if (this.isItem())
            return this.stack.getTag() == null ? EMPTY : this.stack.getTag();
        return EMPTY;
    }

    public void addCount(int amount) {
        this.addCount(amount, false);
    }

    public void addCount(int amount, boolean ignoreFluid) {
        if (ignoreFluid) {
            if (!stack.isEmpty())
                stack.setCount(Math.max(1, stack.getCount() + amount));
            else
                fluidStack.setAmount(Math.max(1, fluidStack.getAmount() + amount));
        } else {
            if (!fluidStack.isEmpty())
                fluidStack.setAmount(Math.max(1, fluidStack.getAmount() + amount));
            else
                stack.setCount(Math.max(1, stack.getCount() + amount));
        }
    }

    public int getAmount() {
        return this.getAmount(false);
    }

    public void setAmount(int amount) {
        if (this.isItem()) {
            this.stack.setCount(amount);
        } else {
            this.fluidStack.setAmount(amount);
        }
    }

    public int getAmount(boolean ignoreFluid) {
        if (ignoreFluid) {
            if (stack.isEmpty())
                return fluidStack.getAmount();
            return stack.getCount();
        } else {
            if (fluidStack.isEmpty())
                return stack.getCount();
            return fluidStack.getAmount();
        }
    }

    public CompoundTag writeToNBT() {
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("count", this.getAmount());
        if (!stack.isEmpty()) {
            ItemStack serialized = stack.copy();
            if (serialized.getCount() > 127)
                serialized.setCount(127);
            nbt.put("Item", serialized.save(new CompoundTag()));
        }
        if (!fluidStack.isEmpty()) {
            nbt.put("Fluid", fluidStack.writeToNBT(new CompoundTag()));
        }

        return nbt;
    }

    public boolean isFluid() {
        return !fluidStack.isEmpty();
    }

    public boolean isItem() {
        return !stack.isEmpty();
    }

    public String getKey() {
        if (key.isEmpty()) {
            if (this.isItem())
                key = BuiltInRegistries.ITEM.getKey(this.stack.getItem()).toString();
            else
                key = BuiltInRegistries.FLUID.getKey(this.getFluidStack().getFluid()).toString();
        }
        return key;
    }

    public SameStack copy() {
        if (this.isItem()) {
            return new SameStack(this.stack.copy());
        } else {
            return new SameStack(this.fluidStack.copy());
        }
    }

    public SameStack copyWithFluid() {
        SameStack sameStack = new SameStack(this.stack.copy());
        sameStack.setFluidStack(this.fluidStack.copy());
        return sameStack;
    }

    public void setAmount(int amount, boolean ignoreFluid) {
        if (ignoreFluid) {
            this.setAmount(amount);
        } else {
            if (this.isFluid()) {
                this.fluidStack.setAmount(amount);
            } else {
                this.stack.setCount(amount);
            }
        }
    }

    public boolean isEmpty() {
        return !this.isItem() && !this.isFluid();
    }
}
