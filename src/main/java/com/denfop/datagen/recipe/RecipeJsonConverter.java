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
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

public final class RecipeJsonConverter {
    private RecipeJsonConverter() {
    }

    public static JsonObject toJson(
            String recipeType,
            BaseMachineRecipe recipe,
            BaseFluidMachineRecipe fluidRecipe
    ) {
        JsonObject json = new JsonObject();

        json.addProperty(
                "type",
                Constants.MOD_ID + ":" + recipeType
        );

        boolean isFluidRecipe = fluidRecipe != null;

        json.addProperty(
                "isFluidRecipe",
                isFluidRecipe
        );

        JsonArray inputs = new JsonArray();

        if (recipe != null && recipe.input != null) {
            serializeItemAndFluidInputs(
                    recipe.input,
                    inputs,
                    false
            );
        }

        if (fluidRecipe != null && fluidRecipe.input != null) {
            IInputItemStack itemStack =
                    fluidRecipe.input.getStack();

            if (itemStack != null) {
                inputs.add(
                        serializeInput(
                                itemStack,
                                true
                        )
                );
            }

            if (fluidRecipe.input.getInputs() != null) {
                for (FluidStack fluid :
                        fluidRecipe.input.getInputs()) {
                    if (fluid != null) {
                        inputs.add(
                                serializeFluid(
                                        fluid,
                                        true
                                )
                        );
                    }
                }
            }
        }

        json.add(
                "inputs",
                inputs
        );

        JsonArray outputs = new JsonArray();

        if (recipe != null && recipe.output != null) {
            serializeItemOutputs(
                    recipe.output,
                    outputs,
                    false
            );
        }

        if (fluidRecipe != null
                && fluidRecipe.getOutput() != null) {
            serializeItemOutputs(
                    fluidRecipe.getOutput(),
                    outputs,
                    true
            );
        }

        if (fluidRecipe != null
                && fluidRecipe.getOutput_fluid() != null) {
            for (FluidStack fluid :
                    fluidRecipe.getOutput_fluid()) {
                if (fluid != null) {
                    outputs.add(
                            serializeFluid(
                                    fluid,
                                    true
                            )
                    );
                }
            }
        }

        json.add(
                "outputs",
                outputs
        );

        if (recipe != null
                && recipe.output != null
                && recipe.output.metadata != null
                && !recipe.output.metadata.isEmpty()) {
            json.add(
                    "params",
                    serializeNBT(
                            recipe.output.metadata
                    )
            );
        } else if (fluidRecipe != null
                && fluidRecipe.getOutput() != null
                && fluidRecipe.getOutput().metadata != null
                && !fluidRecipe.getOutput().metadata.isEmpty()) {
            json.add(
                    "params",
                    serializeNBT(
                            fluidRecipe.getOutput().metadata
                    )
            );
        }

        return json;
    }

    public static JsonObject toJson(
            String recipeType,
            BaseMachineRecipe recipe
    ) {
        return toJson(
                recipeType,
                recipe,
                null
        );
    }

    public static JsonObject toJson(
            String recipeType,
            BaseFluidMachineRecipe fluidRecipe
    ) {
        return toJson(
                recipeType,
                null,
                fluidRecipe
        );
    }

    private static void serializeItemAndFluidInputs(
            IInput input,
            JsonArray inputs,
            boolean toFluidRecipe
    ) {
        if (input == null) {
            return;
        }

        if (input.getInputs() != null) {
            for (IInputItemStack ingredient :
                    input.getInputs()) {
                if (ingredient != null) {
                    inputs.add(
                            serializeInput(
                                    ingredient,
                                    toFluidRecipe
                            )
                    );
                }
            }
        }

        if (input.getFluidInputs() != null) {
            for (FluidStack fluid :
                    input.getFluidInputs()) {
                if (fluid != null) {
                    inputs.add(
                            serializeFluid(
                                    fluid,
                                    toFluidRecipe
                            )
                    );
                }
            }
        }

        if (input.getFluid() != null) {
            FluidStack fluid =
                    input.getFluid();

            if (fluid != null) {
                inputs.add(
                        serializeFluid(
                                fluid,
                                toFluidRecipe
                        )
                );
            }
        }
    }

    private static JsonObject serializeInput(
            IInputItemStack ingredient,
            boolean toFluidRecipe
    ) {
        JsonObject json = new JsonObject();

        if (ingredient == null) {
            json.addProperty(
                    "type",
                    "empty"
            );

            json.addProperty(
                    "id",
                    "minecraft:air"
            );

            json.addProperty(
                    "amount",
                    0
            );

            json.addProperty(
                    "toFluidRecipe",
                    toFluidRecipe
            );

            return json;
        }

        if (ingredient.hasTag()) {
            json.addProperty(
                    "type",
                    "tag"
            );

            json.addProperty(
                    "id",
                    ingredient.getTag()
                            .location()
                            .toString()
            );

            json.addProperty(
                    "amount",
                    ingredient.getAmount()
            );

            json.addProperty(
                    "toFluidRecipe",
                    toFluidRecipe
            );

            return json;
        }

        List<ItemStack> stacks =
                ingredient.getInputs();

        if (stacks == null || stacks.isEmpty()) {
            json.addProperty(
                    "type",
                    "empty"
            );

            json.addProperty(
                    "id",
                    "minecraft:air"
            );

            json.addProperty(
                    "amount",
                    ingredient.getAmount()
            );

            json.addProperty(
                    "toFluidRecipe",
                    toFluidRecipe
            );

            return json;
        }

        ItemStack stack =
                stacks.get(0);

        if (stack == null || stack.isEmpty()) {
            json.addProperty(
                    "type",
                    "empty"
            );

            json.addProperty(
                    "id",
                    "minecraft:air"
            );

            json.addProperty(
                    "amount",
                    ingredient.getAmount()
            );

            json.addProperty(
                    "toFluidRecipe",
                    toFluidRecipe
            );

            return json;
        }

        json.addProperty(
                "type",
                "item"
        );

        json.addProperty(
                "id",
                stack.getItem()
                        .builtInRegistryHolder()
                        .key()
                        .location()
                        .toString()
        );

        json.addProperty(
                "amount",
                ingredient.getAmount()
        );

        json.addProperty(
                "toFluidRecipe",
                toFluidRecipe
        );

        if (stack.hasTag()) {
            json.add(
                    "nbt",
                    serializeNBT(
                            stack.getTag()
                    )
            );
        }

        return json;
    }

    private static void serializeItemOutputs(
            RecipeOutput output,
            JsonArray outputs,
            boolean toFluidRecipe
    ) {
        if (output == null
                || output.inputs == null) {
            return;
        }

        for (IInputItemStack stack :
                output.inputs) {
            if (stack != null) {
                outputs.add(
                        serializeInput(
                                stack,
                                toFluidRecipe
                        )
                );
            }
        }
    }

    private static JsonObject serializeFluid(
            FluidStack fluid,
            boolean toFluidRecipe
    ) {
        JsonObject json =
                new JsonObject();

        if (fluid == null
                || fluid.isEmpty()) {
            json.addProperty(
                    "type",
                    "empty_fluid"
            );

            json.addProperty(
                    "id",
                    "minecraft:empty"
            );

            json.addProperty(
                    "amount",
                    0
            );

            json.addProperty(
                    "toFluidRecipe",
                    toFluidRecipe
            );

            return json;
        }

        json.addProperty(
                "type",
                "fluid"
        );

        json.addProperty(
                "id",
                fluid.getFluid()
                        .builtInRegistryHolder()
                        .key()
                        .location()
                        .toString()
        );

        json.addProperty(
                "amount",
                fluid.getAmount()
        );

        json.addProperty(
                "toFluidRecipe",
                toFluidRecipe
        );

        if (fluid.hasTag()) {
            json.add(
                    "nbt",
                    serializeNBT(
                            fluid.getTag()
                    )
            );
        }

        return json;
    }

    private static JsonObject serializeNBT(
            CompoundTag tag
    ) {
        JsonObject json =
                new JsonObject();

        if (tag == null) {
            return json;
        }

        for (String key :
                tag.getAllKeys()) {
            Tag value =
                    tag.get(key);

            if (value != null) {
                json.add(
                        key,
                        serializeTag(value)
                );
            }
        }

        return json;
    }

    private static JsonElement serializeTag(
            Tag tag
    ) {
        if (tag instanceof CompoundTag compound) {
            return serializeNBT(compound);
        }

        if (tag instanceof ListTag list) {
            JsonArray array =
                    new JsonArray();

            for (Tag element : list) {
                array.add(
                        serializeTag(element)
                );
            }

            return array;
        }

        if (tag instanceof ByteTag value) {
            return new JsonPrimitive(
                    value.getAsByte()
            );
        }

        if (tag instanceof ShortTag value) {
            return new JsonPrimitive(
                    value.getAsShort()
            );
        }

        if (tag instanceof IntTag value) {
            return new JsonPrimitive(
                    value.getAsInt()
            );
        }

        if (tag instanceof LongTag value) {
            return new JsonPrimitive(
                    value.getAsLong()
            );
        }

        if (tag instanceof FloatTag value) {
            return new JsonPrimitive(
                    value.getAsFloat()
            );
        }

        if (tag instanceof DoubleTag value) {
            return new JsonPrimitive(
                    value.getAsDouble()
            );
        }

        if (tag instanceof StringTag value) {
            return new JsonPrimitive(
                    value.getAsString()
            );
        }

        if (tag instanceof ByteArrayTag value) {
            JsonArray array =
                    new JsonArray();

            for (byte b :
                    value.getAsByteArray()) {
                array.add(b);
            }

            return array;
        }

        if (tag instanceof IntArrayTag value) {
            JsonArray array =
                    new JsonArray();

            for (int i :
                    value.getAsIntArray()) {
                array.add(i);
            }

            return array;
        }

        if (tag instanceof LongArrayTag value) {
            JsonArray array =
                    new JsonArray();

            for (long l :
                    value.getAsLongArray()) {
                array.add(l);
            }

            return array;
        }

        throw new IllegalArgumentException(
                "Unsupported NBT tag: "
                        + tag.getClass().getName()
        );
    }

    public static String getOutputName(
            BaseMachineRecipe recipe,
            BaseFluidMachineRecipe fluidRecipe
    ) {
        List<String> names =
                new ArrayList<>();

        if (recipe != null
                && recipe.output != null) {
            addItemOutputNames(
                    names,
                    recipe.output
            );
        }

        if (fluidRecipe != null
                && fluidRecipe.getOutput() != null) {
            addItemOutputNames(
                    names,
                    fluidRecipe.getOutput()
            );
        }

        if (fluidRecipe != null
                && fluidRecipe.getOutput_fluid() != null) {
            for (FluidStack fluid :
                    fluidRecipe.getOutput_fluid()) {
                if (fluid == null
                        || fluid.isEmpty()) {
                    continue;
                }

                String name =
                        fluid.getFluid()
                                .builtInRegistryHolder()
                                .key()
                                .location()
                                .getPath();

                if (name != null
                        && !name.isEmpty()
                        && !names.contains(name)) {
                    names.add(name);
                }
            }
        }

        if (names.isEmpty()) {
            return "empty";
        }

        return String.join(
                "_",
                names
        );
    }

    private static void addItemOutputNames(
            List<String> names,
            RecipeOutput output
    ) {
        if (output == null
                || output.inputs == null) {
            return;
        }

        for (IInputItemStack input :
                output.inputs) {
            if (input == null) {
                continue;
            }

            if (input.hasTag()) {
                String tagName =
                        input.getTag()
                                .location()
                                .getPath()
                                .replace('/', '_')
                                .replace(':', '_');

                if (!tagName.isEmpty()
                        && !names.contains(tagName)) {
                    names.add(tagName);
                }

                continue;
            }

            List<ItemStack> stacks =
                    input.getInputs();

            if (stacks == null
                    || stacks.isEmpty()) {
                continue;
            }

            for (ItemStack stack :
                    stacks) {
                if (stack == null
                        || stack.isEmpty()) {
                    continue;
                }

                String name =
                        stack.getItem()
                                .builtInRegistryHolder()
                                .key()
                                .location()
                                .getPath();

                int slash =
                        name.lastIndexOf('/');

                if (slash >= 0) {
                    name =
                            name.substring(
                                    slash + 1
                            );
                }

                if (!name.isEmpty()
                        && !names.contains(name)) {
                    names.add(name);
                }
            }
        }
    }
}
