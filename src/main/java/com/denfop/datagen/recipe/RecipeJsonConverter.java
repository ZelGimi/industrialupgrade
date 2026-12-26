package com.denfop.datagen.recipe;

import com.denfop.Constants;
import com.denfop.api.recipe.BaseFluidMachineRecipe;
import com.denfop.api.recipe.BaseMachineRecipe;
import com.denfop.api.recipe.IInput;
import com.denfop.api.recipe.RecipeOutput;
import com.denfop.recipe.IInputItemStack;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

public final class RecipeJsonConverter {
    private RecipeJsonConverter() {
    }

    public static JsonObject toJson(
            String recipeType,
            BaseMachineRecipe recipe,
            BaseFluidMachineRecipe fluidRecipe,
            HolderLookup.Provider registries) {
        JsonObject json = new JsonObject();
        json.addProperty("type", Constants.MOD_ID + ":" + recipeType);

        boolean isFluidRecipe = fluidRecipe != null;
        json.addProperty("isFluidRecipe", isFluidRecipe);

        JsonArray inputs = new JsonArray();

        if (recipe != null && recipe.input != null) {
            serializeItemAndFluidInputs(recipe.input, inputs, registries, false);
        }

        if (fluidRecipe != null && fluidRecipe.input != null) {
            IInputItemStack itemStack = fluidRecipe.input.getStack();

            if (shouldSerializeItemInput(itemStack)) {
                inputs.add(serializeInput(itemStack, registries, true));
            }

            if (fluidRecipe.input.getInputs() != null) {
                for (FluidStack fluid : fluidRecipe.input.getInputs()) {
                    if (fluid != null) {
                        inputs.add(serializeFluid(fluid, registries, true));
                    }
                }
            }
        }

        json.add("inputs", inputs);

        JsonArray outputs = new JsonArray();

        if (recipe != null && recipe.output != null) {
            serializeItemOutputs(recipe.output, outputs, registries, false);
        }

        if (fluidRecipe != null && fluidRecipe.getOutput() != null) {
            serializeItemOutputs(fluidRecipe.getOutput(), outputs, registries, true);
        }

        if (fluidRecipe != null && fluidRecipe.getOutput_fluid() != null) {
            for (FluidStack fluid : fluidRecipe.getOutput_fluid()) {
                if (fluid != null) {
                    outputs.add(serializeFluid(fluid, registries, true));
                }
            }
        }

        json.add("outputs", outputs);

        if (recipe != null
                && recipe.output != null
                && recipe.output.metadata != null
                && !recipe.output.metadata.isEmpty()) {
            json.add("params", serializeNBT(recipe.output.metadata));
        } else if (fluidRecipe != null
                && fluidRecipe.getOutput() != null
                && fluidRecipe.getOutput().metadata != null
                && !fluidRecipe.getOutput().metadata.isEmpty()) {
            json.add("params", serializeNBT(fluidRecipe.getOutput().metadata));
        }

        return json;
    }

    public static JsonObject toJson(
            String recipeType,
            BaseMachineRecipe recipe,
            HolderLookup.Provider registries) {
        return toJson(recipeType, recipe, null, registries);
    }

    public static JsonObject toJson(
            String recipeType,
            BaseFluidMachineRecipe fluidRecipe,
            HolderLookup.Provider registries) {
        return toJson(recipeType, null, fluidRecipe, registries);
    }

    private static boolean hasNormalRecipeInputs(BaseMachineRecipe recipe) {
        if (recipe == null || recipe.input == null || recipe.input.getInputs() == null) {
            return false;
        }

        for (IInputItemStack input : recipe.input.getInputs()) {
            if (input != null) {
                return true;
            }
        }

        return false;
    }

    private static boolean isOnlyFluidRecipe(BaseFluidMachineRecipe recipe) {
        if (recipe == null || recipe.input == null) {
            return false;
        }

        boolean hasFluid = recipe.input.getInputs() != null
                && recipe.input.getInputs().stream().anyMatch(fluid -> fluid != null);

        boolean hasItem = recipe.input.getStack() != null;

        return hasFluid && !hasItem;
    }

    private static boolean shouldSerializeItemInput(IInputItemStack input) {
        return input != null;
    }

    private static void serializeItemAndFluidInputs(
            IInput input,
            JsonArray inputs,
            HolderLookup.Provider registries,
            boolean toFluidRecipe) {
        if (input == null) {
            return;
        }

        if (input.getInputs() != null) {
            for (IInputItemStack ingredient : input.getInputs()) {
                if (ingredient != null) {
                    inputs.add(serializeInput(ingredient, registries, toFluidRecipe));
                }
            }
        }

        if (input.getFluidInputs() != null) {
            for (FluidStack fluid : input.getFluidInputs()) {
                if (fluid != null) {
                    inputs.add(serializeFluid(fluid, registries, toFluidRecipe));
                }
            }
        }

        if (input.getFluid() != null) {
            inputs.add(serializeFluid(input.getFluid(), registries, toFluidRecipe));
        }
    }

    private static JsonObject serializeInput(
            IInputItemStack ingredient,
            HolderLookup.Provider registries,
            boolean toFluidRecipe) {
        JsonObject json = new JsonObject();

        if (ingredient == null) {
            json.addProperty("type", "empty");
            json.addProperty("id", "minecraft:air");
            json.addProperty("amount", 0);
            json.addProperty("toFluidRecipe", toFluidRecipe);
            return json;
        }

        if (ingredient.hasTag()) {
            json.addProperty("type", "tag");
            json.addProperty("id", ingredient.getTag().location().toString());
            json.addProperty("amount", ingredient.getAmount());
            json.addProperty("toFluidRecipe", toFluidRecipe);
            return json;
        }

        List<ItemStack> stacks = ingredient.getInputs();

        if (stacks == null || stacks.isEmpty()) {
            json.addProperty("type", "empty");
            json.addProperty("id", "minecraft:air");
            json.addProperty("amount", ingredient.getAmount());
            json.addProperty("toFluidRecipe", toFluidRecipe);
            return json;
        }

        ItemStack stack = stacks.get(0);

        if (stack == null || stack.isEmpty()) {
            json.addProperty("type", "empty");
            json.addProperty("id", "minecraft:air");
            json.addProperty("amount", ingredient.getAmount());
            json.addProperty("toFluidRecipe", toFluidRecipe);
            return json;
        }

        json.addProperty("type", "item");
        json.addProperty(
                "id",
                BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()
        );
        json.addProperty("amount", ingredient.getAmount());
        json.addProperty("toFluidRecipe", toFluidRecipe);

        addDataComponents(json, stack, registries);

        return json;
    }

    private static void serializeItemOutputs(
            RecipeOutput output,
            JsonArray outputs,
            HolderLookup.Provider registries,
            boolean toFluidRecipe) {
        if (output == null || output.inputs == null) {
            return;
        }

        for (IInputItemStack stack : output.inputs) {
            if (stack != null) {
                outputs.add(serializeInput(stack, registries, toFluidRecipe));
            }
        }
    }

    private static JsonObject serializeFluid(
            FluidStack fluid,
            HolderLookup.Provider registries,
            boolean toFluidRecipe) {
        JsonObject json = new JsonObject();

        if (fluid == null || fluid.isEmpty()) {
            json.addProperty("type", "empty_fluid");
            json.addProperty("id", "minecraft:empty");
            json.addProperty("amount", 0);
            json.addProperty("toFluidRecipe", toFluidRecipe);
            return json;
        }

        json.addProperty("type", "fluid");
        json.addProperty(
                "id",
                BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString()
        );
        json.addProperty("amount", fluid.getAmount());
        json.addProperty("toFluidRecipe", toFluidRecipe);

        addDataComponents(json, fluid, registries);

        return json;
    }

    private static void addDataComponents(
            JsonObject json,
            ItemStack stack,
            HolderLookup.Provider registries) {
        if (stack == null || stack.isEmpty() || stack.isComponentsPatchEmpty()) {
            return;
        }

        JsonElement components = encodeDataComponentPatch(
                stack.getComponentsPatch(),
                registries
        );

        if (components != null
                && !components.isJsonNull()
                && components.isJsonObject()
                && !components.getAsJsonObject().entrySet().isEmpty()) {
            json.add("components", components);
        }
    }

    private static void addDataComponents(
            JsonObject json,
            FluidStack stack,
            HolderLookup.Provider registries) {
        if (stack == null || stack.isEmpty() || stack.isComponentsPatchEmpty()) {
            return;
        }

        JsonElement components = encodeDataComponentPatch(
                stack.getComponentsPatch(),
                registries
        );

        if (components != null
                && !components.isJsonNull()
                && components.isJsonObject()
                && !components.getAsJsonObject().entrySet().isEmpty()) {
            json.add("components", components);
        }
    }

    private static JsonElement encodeDataComponentPatch(
            DataComponentPatch patch,
            HolderLookup.Provider registries) {
        if (patch == null || patch == DataComponentPatch.EMPTY) {
            return null;
        }

        RegistryOps<JsonElement> ops =
                registries.createSerializationContext(JsonOps.INSTANCE);

        return DataComponentPatch.CODEC
                .encodeStart(ops, patch)
                .resultOrPartial(error ->
                        System.out.println("Failed to encode DataComponentPatch: " + error))
                .orElse(null);
    }

    private static JsonObject serializeNBT(CompoundTag tag) {
        JsonObject json = new JsonObject();

        if (tag == null) {
            return json;
        }

        for (String key : tag.getAllKeys()) {
            Tag value = tag.get(key);

            if (value != null) {
                json.add(key, serializeTag(value));
            }
        }

        return json;
    }

    private static JsonElement serializeTag(Tag tag) {
        if (tag instanceof CompoundTag compound) {
            return serializeNBT(compound);
        }

        if (tag instanceof ListTag list) {
            JsonArray array = new JsonArray();

            for (Tag element : list) {
                array.add(serializeTag(element));
            }

            return array;
        }

        if (tag instanceof ByteTag value) {
            return new JsonPrimitive(value.getAsByte());
        }

        if (tag instanceof ShortTag value) {
            return new JsonPrimitive(value.getAsShort());
        }

        if (tag instanceof IntTag value) {
            return new JsonPrimitive(value.getAsInt());
        }

        if (tag instanceof LongTag value) {
            return new JsonPrimitive(value.getAsLong());
        }

        if (tag instanceof FloatTag value) {
            return new JsonPrimitive(value.getAsFloat());
        }

        if (tag instanceof DoubleTag value) {
            return new JsonPrimitive(value.getAsDouble());
        }

        if (tag instanceof StringTag value) {
            return new JsonPrimitive(value.getAsString());
        }

        if (tag instanceof ByteArrayTag value) {
            JsonArray array = new JsonArray();

            for (byte b : value.getAsByteArray()) {
                array.add(b);
            }

            return array;
        }

        if (tag instanceof IntArrayTag value) {
            JsonArray array = new JsonArray();

            for (int i : value.getAsIntArray()) {
                array.add(i);
            }

            return array;
        }

        if (tag instanceof LongArrayTag value) {
            JsonArray array = new JsonArray();

            for (long l : value.getAsLongArray()) {
                array.add(l);
            }

            return array;
        }

        throw new IllegalArgumentException(
                "Unsupported NBT tag: " + tag.getClass().getName()
        );
    }

    public static String getOutputName(
            BaseMachineRecipe recipe,
            BaseFluidMachineRecipe fluidRecipe) {
        List<String> names = new ArrayList<>();

        if (recipe != null && recipe.output != null) {
            addItemOutputNames(names, recipe.output);
        }

        if (fluidRecipe != null && fluidRecipe.getOutput() != null) {
            addItemOutputNames(names, fluidRecipe.getOutput());
        }

        if (fluidRecipe != null && fluidRecipe.getOutput_fluid() != null) {
            for (FluidStack fluid : fluidRecipe.getOutput_fluid()) {
                if (fluid == null || fluid.isEmpty()) {
                    continue;
                }

                String name = BuiltInRegistries.FLUID
                        .getKey(fluid.getFluid())
                        .getPath();

                if (name != null && !name.isEmpty() && !names.contains(name)) {
                    names.add(name);
                }
            }
        }

        if (names.isEmpty()) {
            return "empty";
        }

        return String.join("_", names);
    }

    private static void addItemOutputNames(
            List<String> names,
            RecipeOutput output) {
        if (output == null || output.inputs == null) {
            return;
        }

        for (IInputItemStack input : output.inputs) {
            if (input == null) {
                continue;
            }

            if (input.hasTag()) {
                String tagName = input.getTag()
                        .location()
                        .getPath()
                        .replace('/', '_')
                        .replace(':', '_');

                if (!tagName.isEmpty() && !names.contains(tagName)) {
                    names.add(tagName);
                }

                continue;
            }

            List<ItemStack> stacks = input.getInputs();

            if (stacks == null || stacks.isEmpty()) {
                continue;
            }

            for (ItemStack stack : stacks) {
                if (stack == null || stack.isEmpty()) {
                    continue;
                }

                String name = BuiltInRegistries.ITEM
                        .getKey(stack.getItem())
                        .getPath();

                int slash = name.lastIndexOf('/');

                if (slash >= 0) {
                    name = name.substring(slash + 1);
                }

                if (!name.isEmpty() && !names.contains(name)) {
                    names.add(name);
                }
            }
        }
    }
}
