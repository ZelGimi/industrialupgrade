package com.denfop.api.recipe;


import com.denfop.serialization.LegacyNbt;
import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputItemStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class BaseMachineRecipe {

    public final IInput input;
    public final RecipeOutput output;

    public BaseMachineRecipe(IInput input, RecipeOutput output) {
        this.input = input;
        this.output = output;
    }

    public static BaseMachineRecipe readNBT(CompoundTag tag, RegistryAccess access) {
        Input input = Input.readNBT(tag.getCompoundOrEmpty("Input"), access);

        List<IInputItemStack> items = new ArrayList<>();
        ListTag itemsTag = LegacyNbt.getList(tag, "Items", Tag.TAG_COMPOUND);
        for (Tag t : itemsTag) {
            if (t instanceof CompoundTag itemTag) {
                items.add(InputItemStack.create(itemTag, access));
            }
        }
        CompoundTag metadata = LegacyNbt.contains(tag, "Metadata", Tag.TAG_COMPOUND)
                ? tag.getCompoundOrEmpty("Metadata")
                : null;

        RecipeOutput output = new RecipeOutput(metadata, items,false);
        return new BaseMachineRecipe(input, output);
    }


    public boolean matches(List<ItemStack> stacks) {
        for (int i = 0; i < stacks.size(); i++) {
            if (this.input.getInputs().get(i).matches(stacks.get(i))) {
                return true;
            }
        }
        return false;
    }

    public RecipeOutput getOutput() {
        return this.output;
    }


    public CompoundTag writeNBT(RegistryAccess access) {
        CompoundTag tag = new CompoundTag();
        tag.put("Input", input.writeNBT(access));
        ListTag itemsTag = new ListTag();
        if (output != null)
            if (output.inputs != null)
                for (IInputItemStack stack : output.inputs) {
                        itemsTag.add(stack.writeNBT(access));
                }
        if (!itemsTag.isEmpty())
            tag.put("Items", itemsTag);
        if (output != null && output.metadata != null) {
            tag.put("Metadata", output.metadata);
        }

        return tag;
    }

    public BaseMachineRecipe reload() {
        input.getInputs().forEach(IInputItemStack::reload);
        if (output != null)
        output.reload();
        return this;
    }
}
