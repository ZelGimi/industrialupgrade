package com.denfop.api.storage.autocrafting;

import com.denfop.api.storage.PatternItem;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.utils.ModUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record PatternStack(List<SameStack> inputs, List<SameStack> output, TypeRecipe typeRecipe,
                           Identifier location) {

    public static boolean hasPatternComponent(ItemStack stack) {
        return stack.has(DataComponentsInit.PATTERN_DATA);
    }

    public static PatternStack readFromComponent(ItemStack stack, HolderLookup.Provider access) {
        CompoundTag tag = stack.get(DataComponentsInit.PATTERN_DATA);
        if (tag == null || tag.isEmpty()) {
            return null;
        }
        return readFromNBT(tag, access);
    }

    public static PatternStack readFromNBT(CompoundTag nbt, HolderLookup.Provider access) {
        if (nbt == null || nbt.isEmpty() || !nbt.contains("Inputs")) {
            return null;
        }

        List<SameStack> inputs = new ArrayList<>();
        List<SameStack> outputs = new ArrayList<>();

        ListTag inputsList = nbt.getListOrEmpty("Inputs");
        for (Tag value : inputsList) {
            if (!(value instanceof CompoundTag inputNBT)) {
                continue;
            }
            SameStack sameStack = SameStack.readFromNBT(inputNBT, access);
            if (sameStack != null) {
                inputs.add(sameStack);
            }
        }

        Identifier resourceLocation = Identifier.tryParse(nbt.getStringOr("location", ""));

        ListTag outputsList = nbt.getListOrEmpty("Outputs");
        for (Tag value : outputsList) {
            if (!(value instanceof CompoundTag outputNBT)) {
                continue;
            }
            SameStack sameStack = SameStack.readFromNBT(outputNBT, access);
            if (sameStack != null && !(sameStack.getStack().isEmpty() && sameStack.getFluidStack().isEmpty())) {
                outputs.add(sameStack);
            }
        }

        TypeRecipe typeRecipe = TypeRecipe.valueOf(nbt.getStringOr("TypeRecipe", ""));

        return new PatternStack(inputs, outputs, typeRecipe, resourceLocation);
    }

    public CompoundTag writeToNBT(HolderLookup.Provider access) {
        CompoundTag nbt = new CompoundTag();

        ListTag inputsList = new ListTag();
        for (SameStack s : inputs) {
            if (s.isItem() || s.isFluid()) {
                inputsList.add(s.writeToNBT(access));
            }
        }
        nbt.put("Inputs", inputsList);

        ListTag outputsList = new ListTag();
        for (SameStack s : output) {
            outputsList.add(s.writeToNBT(access));
        }
        nbt.put("Outputs", outputsList);

        nbt.putString("location", location.toString());
        nbt.putString("TypeRecipe", typeRecipe.name());

        return nbt;
    }

    public boolean matches(List<SameStack> remaining) {
        if (remaining.size() != inputs.size()) {
            return false;
        }

        for (SameStack required : inputs) {
            boolean matched = false;

            for (SameStack provided : new ArrayList<>(remaining)) {
                if (required.equals(provided)) {
                    matched = true;
                    remaining.remove(provided);
                    break;
                }
            }

            if (!matched) {
                return false;
            }
        }

        return true;
    }

    public ItemStack writePattern(ItemStack stack, RegistryAccess access) {
        if (!(stack.getItem() instanceof PatternItem)) {
            return stack;
        }

        stack.set(DataComponentsInit.PATTERN_DATA, writeToNBT(access));
        return stack;
    }

    public ItemStack writePatternLegacy(ItemStack stack, RegistryAccess access) {
        if (!(stack.getItem() instanceof PatternItem)) {
            return stack;
        }
        ModUtils.nbt(stack).put("pattern", writeToNBT(access));
        return stack;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PatternStack that = (PatternStack) o;
        return typeRecipe == that.typeRecipe && Objects.equals(location, that.location)
                && sameRecipeStacks(inputs, that.inputs) && sameRecipeStacks(output, that.output);
    }

    @Override
    public int hashCode() {
        return Objects.hash(recipeStacksHash(inputs), recipeStacksHash(output), typeRecipe, location);
    }

    private static boolean sameRecipeStacks(List<SameStack> first, List<SameStack> second) {
        if (first.size() != second.size()) return false;
        for (int i = 0; i < first.size(); i++) {
            if (!first.get(i).equals(second.get(i)) || first.get(i).getAmount() != second.get(i).getAmount()) return false;
        }
        return true;
    }

    private static int recipeStacksHash(List<SameStack> stacks) {
        int hash = 1;
        for (SameStack stack : stacks) hash = 31 * hash + Objects.hash(stack, stack.getAmount());
        return hash;
    }
}