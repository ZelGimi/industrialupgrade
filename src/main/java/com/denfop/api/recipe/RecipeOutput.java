package com.denfop.api.recipe;

import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputItemStack;
import com.denfop.recipe.InputOreDict;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

public final class RecipeOutput {
    public final List<ItemStack> items;

    public final List<IInputItemStack> inputs;

    public final CompoundTag metadata;

    public RecipeOutput(CompoundTag metadata, List<ItemStack> items) {
        this.metadata = metadata;
        this.items = items;

        this.inputs = new ArrayList<>();

        if (items != null) {
            for (ItemStack stack : items) {
                if (stack != null && !stack.isEmpty()) {
                    this.inputs.add(new InputItemStack(stack));
                }
            }
        }
    }

    public RecipeOutput(CompoundTag metadata, ItemStack... items) {
        this(metadata, Arrays.asList(items));
    }

    public RecipeOutput reload() {
        inputs.forEach(IInputItemStack::reload);
        return new RecipeOutput(metadata, inputs, false);
    }

    public RecipeOutput(
            CompoundTag metadata,
            IInputItemStack... inputs
    ) {
        this.metadata = metadata;
        this.inputs = new ArrayList<>();

        this.items = new ArrayList<>();

        if (inputs != null) {
            for (IInputItemStack input : inputs) {
                if (input == null) {
                    continue;
                }

                this.inputs.add(input);

                if (input instanceof InputItemStack itemStack) {
                    List<ItemStack> stacks = itemStack.getInputs();

                    if (stacks != null) {
                        for (ItemStack stack : stacks) {
                            if (stack != null && !stack.isEmpty()) {
                                this.items.add(stack.copy());
                            }
                        }
                    }
                }
                if (input instanceof InputOreDict itemStack) {
                    List<ItemStack> stacks = itemStack.getInputs();

                    if (stacks != null && !stacks.isEmpty()) {
                        this.items.add(stacks.get(0).copy());
                    }
                }
            }
        }
    }

    public RecipeOutput(
            CompoundTag metadata,
            List<IInputItemStack> inputs,
            boolean inputMode
    ) {
        this.metadata = metadata;

        this.inputs = new ArrayList<>();

        this.items = new ArrayList<>();

        if (inputs != null) {
            for (IInputItemStack input : inputs) {
                if (input == null) {
                    continue;
                }

                this.inputs.add(input);

                if (input instanceof InputItemStack itemStack) {
                    List<ItemStack> stacks = itemStack.getInputs();

                    if (stacks != null) {
                        for (ItemStack stack : stacks) {
                            if (stack != null && !stack.isEmpty()) {
                                this.items.add(stack.copy());
                            }
                        }
                    }
                }
                if (input instanceof InputOreDict itemStack) {
                    List<ItemStack> stacks = itemStack.getInputs();

                    if (stacks != null && !stacks.isEmpty()) {
                        this.items.add(stacks.get(0).copy());
                    }
                }
            }
        }
    }

    public List<IInputItemStack> getInputs() {
        return inputs;
    }

    public List<ItemStack> getItems() {
        return items;
    }

    public static boolean hasUnresolvedItemTags(List<IInputItemStack> descriptors) {
        if (descriptors == null)
            return false;
        for (IInputItemStack descriptor : descriptors) {
            if (descriptor != null && descriptor.hasTag()
                    && descriptor.getInputs().stream().noneMatch(stack -> stack != null && !stack.isEmpty())) {
                return true;
            }
        }
        return false;
    }

    public boolean hasItemResults() {
        return items != null && items.stream().anyMatch(stack -> stack != null && !stack.isEmpty());
    }

    public boolean hasInputOutputs() {
        return !inputs.isEmpty();
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof RecipeOutput ro)) {
            return false;
        }

        if (this.inputs.size() != ro.inputs.size()) {
            return false;
        }

        if (this.metadata == null && ro.metadata != null) {
            return false;
        }

        if (this.metadata != null && ro.metadata == null) {
            return false;
        }

        if (this.metadata != null &&
                !this.metadata.equals(ro.metadata)) {
            return false;
        }

        Iterator<IInputItemStack> itA = this.inputs.iterator();
        Iterator<IInputItemStack> itB = ro.inputs.iterator();

        while (itA.hasNext() && itB.hasNext()) {
            IInputItemStack a = itA.next();
            IInputItemStack b = itB.next();

            if (!a.equals(b)) {
                return false;
            }
        }

        return true;
    }
}
