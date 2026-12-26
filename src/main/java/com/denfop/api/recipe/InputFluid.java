package com.denfop.api.recipe;

import com.denfop.serialization.StackNbt;


import com.denfop.serialization.LegacyNbt;
import com.denfop.api.Recipes;
import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputItemStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class InputFluid implements IInputFluid {

    private final List<FluidStack> inputsfluid;
    private IInputItemStack stack = null;

    public InputFluid(FluidStack... inputs) {
        this.inputsfluid = Arrays.asList(inputs);
    }

    public InputFluid(String stack) {
        this.stack = Recipes.inputFactory.getInput(stack);
        inputsfluid = Collections.emptyList();
    }

    public InputFluid(ItemStack stack) {
        this.stack = Recipes.inputFactory.getInput(stack);
        inputsfluid = Collections.emptyList();
    }

    public InputFluid(IInputItemStack stack) {
        this.stack = Recipes.inputFactory.getInput(stack);
        inputsfluid = Collections.emptyList();
    }

    public InputFluid(ItemStack stack, FluidStack... inputs) {
        this.stack = Recipes.inputFactory.getInput(stack);
        inputsfluid = Arrays.asList(inputs);
    }

    public InputFluid(IInputItemStack stack, FluidStack... inputs) {
        this.stack = Recipes.inputFactory.getInput(stack);
        inputsfluid = Arrays.asList(inputs);
    }
    public InputFluid(IInputItemStack stack, List<FluidStack> inputs) {
        this.stack = Recipes.inputFactory.getInput(stack);
        inputsfluid = inputs;
    }
    public InputFluid(List<FluidStack> inputs) {
        this.inputsfluid = inputs;
    }

    public static InputFluid readNBT(CompoundTag tag, RegistryAccess access) {
        List<FluidStack> fluids = new ArrayList<>();

        if (LegacyNbt.contains(tag, "Fluids", Tag.TAG_LIST)) {
            ListTag fluidsTag = LegacyNbt.getList(tag, "Fluids", Tag.TAG_COMPOUND);

            for (int i = 0; i < fluidsTag.size(); i++) {
                CompoundTag fluidCompound = fluidsTag.getCompoundOrEmpty(i);

                if (fluidCompound.isEmpty()) {
                    fluids.add(FluidStack.EMPTY);
                } else {
                    FluidStack fluid = StackNbt.readFluid(access, fluidCompound);
                    fluids.add(fluid);
                }
            }
        }

        IInputItemStack stack = null;

        if (LegacyNbt.contains(tag, "Stack", Tag.TAG_COMPOUND)) {
            CompoundTag stackTag = tag.getCompoundOrEmpty("Stack");

            if (!stackTag.isEmpty()) {
                stack = InputItemStack.create(stackTag, access);
            }
        }

        InputFluid inputFluid = new InputFluid(fluids);

        if (stack != null) {
            inputFluid.setStack(stack);
        }

        return inputFluid;
    }

    @Override
    public List<FluidStack> getInputs() {
        return this.inputsfluid;
    }

    @Override
    public IInputItemStack getStack() {
        return stack;
    }

    private void setStack(IInputItemStack stack) {
        this.stack = stack;
    }

    @Override
    public CompoundTag writeNBT(RegistryAccess access) {
        CompoundTag tag = new CompoundTag();
        ListTag fluidsTag = new ListTag();
        for (FluidStack fluid : inputsfluid) {
            if (!fluid.isEmpty())
                fluidsTag.add(StackNbt.writeFluid(fluid, access));

        }
        tag.put("Fluids", fluidsTag);

        if (stack != null) {
            tag.put("Stack", stack.writeNBT(access));
        }

        return tag;
    }
}
