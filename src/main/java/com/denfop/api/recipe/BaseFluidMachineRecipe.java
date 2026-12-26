package com.denfop.api.recipe;

import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class BaseFluidMachineRecipe {
    public final IInputFluid input;
    public final List<FluidStack> output_fluid;
    private final RecipeOutput output;

    public BaseFluidMachineRecipe(IInputFluid input, List<FluidStack> output) {
        this.input = input;
        this.output_fluid = output;
        this.output = null;
    }

    public BaseFluidMachineRecipe(IInputFluid input, RecipeOutput output) {
        this.input = input;
        this.output_fluid = new ArrayList<>();
        this.output = output;
    }

    public BaseFluidMachineRecipe(IInputFluid input, RecipeOutput output, List<FluidStack> output_fluid) {
        this.input = input;
        this.output_fluid = output_fluid;
        this.output = output;
    }

    public static BaseFluidMachineRecipe readNBT(CompoundTag tag) {
        IInputFluid input = InputFluid.readNBT(tag.getCompound("Input"));

        List<FluidStack> fluids = new ArrayList<>();
        ListTag fluidsTag = tag.getList("OutputFluids", Tag.TAG_COMPOUND);

        for (Tag fluidTag : fluidsTag) {
            if (fluidTag instanceof CompoundTag fluidCompound) {
                fluids.add(FluidStack.loadFluidStackFromNBT(fluidCompound));
            }
        }

        ListTag itemsTag = tag.getList("OutputItems", Tag.TAG_COMPOUND);
        List<IInputItemStack> items = new ArrayList<>();
        for (Tag t : itemsTag) {
            if (t instanceof CompoundTag itemTag) {
                items.add(InputItemStack.create(itemTag));
            }
        }

        CompoundTag metadata = tag.contains("Metadata", Tag.TAG_COMPOUND)
                ? tag.getCompound("Metadata")
                : null;

        RecipeOutput output = new RecipeOutput(metadata, items, false);

        return new BaseFluidMachineRecipe(input, output, fluids);
    }

    public CompoundTag writeNBT() {
        CompoundTag tag = new CompoundTag();

            tag.put("Input", input.writeNBT());

            ListTag fluidsTag = new ListTag();
            for (FluidStack fluid : output_fluid) {
                CompoundTag fluidTag = new CompoundTag();
                fluid.writeToNBT(fluidTag);
                fluidsTag.add(fluidTag);
        }
            tag.put("OutputFluids", fluidsTag);

            ListTag itemsTag = new ListTag();
            if (output != null)
            if (output.inputs != null)
                for (IInputItemStack stack : output.inputs) {
                        itemsTag.add(stack.writeNBT());
                }
            tag.put("OutputItems", itemsTag);

            if (output != null)
            if (output.metadata != null) {
                    tag.put("Metadata", output.metadata);
            }

        return tag;
    }

    public boolean matches(List<FluidStack> stacks) {
        for (int i = 0; i < stacks.size(); i++) {
            if (this.input.getInputs().get(i).getFluid().equals(stacks.get(i).getFluid())) {
                return true;
            }
        }
        return false;
    }

    public RecipeOutput getOutput() {
        return this.output;
    }

    public List<FluidStack> getOutput_fluid() {
        return output_fluid;
    }

    public IInputFluid getInput() {
        return input;
    }

    public BaseFluidMachineRecipe reload() {
        if (input.getStack() != null)
            input.getStack().reload();
        return new BaseFluidMachineRecipe(input, output == null ? null : output.reload(), output_fluid);
    }
}
