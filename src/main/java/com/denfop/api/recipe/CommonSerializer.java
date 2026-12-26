package com.denfop.api.recipe;

import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputFluidStack;
import com.denfop.recipe.InputItemStack;
import com.denfop.recipe.InputOreDict;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CommonSerializer implements RecipeSerializer<IndustrialRecipe> {
    public static final CommonSerializer INSTANCE = new CommonSerializer();

    private record ParsedInput(
            IInputItemStack item,
            FluidStack fluid,
            boolean toFluidRecipe
    ) {
    }

    @Override
    public IndustrialRecipe fromJson(ResourceLocation id, JsonObject json) {
        String recipeType = GsonHelper.getAsString(json, "type");
        boolean isFluidRecipe = GsonHelper.getAsBoolean(json, "isFluidRecipe", false);

        List<IInputItemStack> inputItemStacksBaseRecipe = new ArrayList<>();
        List<FluidStack> inputFluidStacksBaseRecipe = new ArrayList<>();
        List<IInputItemStack> inputItemStacksFluidRecipe = new ArrayList<>();
        List<FluidStack> inputFluidStacksFluidRecipe = new ArrayList<>();

        if (GsonHelper.isValidNode(json, "inputs")) {
            JsonArray inArray = GsonHelper.getAsJsonArray(json, "inputs");

            for (JsonElement element : inArray) {
                if (!element.isJsonObject()) {
                    continue;
                }

                ParsedInput parsed = deserializeInput(element.getAsJsonObject());

                if (parsed == null) {
                    continue;
                }

                if (parsed.toFluidRecipe()) {
                    if (parsed.fluid() != null) {
                        inputFluidStacksFluidRecipe.add(parsed.fluid());
                    }

                    if (parsed.item() != null) {
                        inputItemStacksFluidRecipe.add(parsed.item());
                    }
                } else {
                    if (parsed.fluid() != null) {
                        inputFluidStacksBaseRecipe.add(parsed.fluid());
                    }

                    if (parsed.item() != null) {
                        inputItemStacksBaseRecipe.add(parsed.item());
                    }
                }
            }
        }

        List<IInputItemStack> outputItemStacksBaseRecipe = new ArrayList<>();
        List<FluidStack> outputFluidStacksBaseRecipe = new ArrayList<>();
        List<IInputItemStack> outputItemStacksFluidRecipe = new ArrayList<>();
        List<FluidStack> outputFluidStacksFluidRecipe = new ArrayList<>();

        if (GsonHelper.isValidNode(json, "outputs")) {
            JsonArray outArray = GsonHelper.getAsJsonArray(json, "outputs");

            for (JsonElement element : outArray) {
                if (!element.isJsonObject()) {
                    continue;
                }

                ParsedInput parsed = deserializeOutput(element.getAsJsonObject());

                if (parsed == null) {
                    continue;
                }

                if (parsed.toFluidRecipe()) {
                    if (parsed.fluid() != null) {
                        outputFluidStacksFluidRecipe.add(parsed.fluid());
                    }

                    if (parsed.item() != null) {
                        outputItemStacksFluidRecipe.add(parsed.item());
                    }
                } else {
                    if (parsed.fluid() != null) {
                        outputFluidStacksBaseRecipe.add(parsed.fluid());
                    }

                    if (parsed.item() != null) {
                        outputItemStacksBaseRecipe.add(parsed.item());
                    }
                }
            }
        }

        Map<String, Object> params = new HashMap<>();

        if (json.has("params") && json.get("params").isJsonObject()) {
            JsonObject pJson = json.getAsJsonObject("params");

            for (String key : pJson.keySet()) {
                JsonElement value = pJson.get(key);

                if (value.isJsonPrimitive()) {
                    if (value.getAsJsonPrimitive().isBoolean()) {
                        params.put(key, value.getAsBoolean());
                    } else if (value.getAsJsonPrimitive().isNumber()) {
                        params.put(key, value.getAsNumber());
                    } else {
                        params.put(key, value.getAsString());
                    }
                }
            }
        }

        CompoundTag compoundTag = new CompoundTag();

        for (Map.Entry<String, Object> entry : params.entrySet()) {
            if (entry.getValue() instanceof Boolean booleanValue) {
                compoundTag.putBoolean(entry.getKey(), booleanValue);
            } else if (entry.getValue() instanceof Number numberValue) {
                compoundTag.putDouble(entry.getKey(), numberValue.doubleValue());
            } else if (entry.getValue() instanceof String stringValue) {
                compoundTag.putString(entry.getKey(), stringValue);
            }
        }

        BaseMachineRecipe baseMachineRecipe = null;

        if (!inputItemStacksBaseRecipe.isEmpty() || !inputFluidStacksBaseRecipe.isEmpty()) {
            Input input = null;

            if (!inputItemStacksBaseRecipe.isEmpty() && inputFluidStacksBaseRecipe.isEmpty()) {
                input = new Input(inputItemStacksBaseRecipe);
            } else if (!inputItemStacksBaseRecipe.isEmpty() && !inputFluidStacksBaseRecipe.isEmpty()) {
                input = new Input(
                        inputFluidStacksBaseRecipe.get(0),
                        inputItemStacksBaseRecipe
                );
            }

            if (input != null) {
                RecipeOutput output = new RecipeOutput(
                        compoundTag,
                        outputItemStacksBaseRecipe.isEmpty()
                        ? List.of(InputItemStack.EMPTY)
                        : outputItemStacksBaseRecipe,
                        true
                );

                baseMachineRecipe = new BaseMachineRecipe(input, output);
            }
        }

        BaseFluidMachineRecipe fluidMachineRecipe = null;

        if (isFluidRecipe) {
            InputFluid input;

            if (!inputItemStacksFluidRecipe.isEmpty()) {
                input = new InputFluid(
                        inputItemStacksFluidRecipe.get(0),
                        inputFluidStacksFluidRecipe.toArray(new FluidStack[0])
                );
            } else {
                input = new InputFluid(
                        inputFluidStacksFluidRecipe.toArray(new FluidStack[0])
                );
            }

            if (!outputItemStacksFluidRecipe.isEmpty()
                    && outputFluidStacksFluidRecipe.isEmpty()) {
                RecipeOutput output = new RecipeOutput(
                        compoundTag,
                        outputItemStacksFluidRecipe.get(0)
                );

                fluidMachineRecipe = new BaseFluidMachineRecipe(input, output);
            } else if (!outputItemStacksFluidRecipe.isEmpty()
                    && !outputFluidStacksFluidRecipe.isEmpty()) {
                RecipeOutput output = new RecipeOutput(
                        compoundTag,
                        outputItemStacksFluidRecipe.get(0)
                );

                fluidMachineRecipe = new BaseFluidMachineRecipe(
                        input,
                        output,
                        outputFluidStacksFluidRecipe
                );
            } else if (outputItemStacksFluidRecipe.isEmpty()
                    && !outputFluidStacksFluidRecipe.isEmpty()) {
                fluidMachineRecipe = new BaseFluidMachineRecipe(
                        input,
                        outputFluidStacksFluidRecipe
                );
            } else {
                RecipeOutput output = new RecipeOutput(
                        compoundTag,
                        List.of(InputItemStack.EMPTY),
                        true
                );

                fluidMachineRecipe = new BaseFluidMachineRecipe(input, output);
            }
        }

        if (baseMachineRecipe == null && fluidMachineRecipe == null) {
            return IndustrialRecipe.EMPTY;
        }

        return new IndustrialRecipe(
                id,
                recipeType,
                isFluidRecipe,
                baseMachineRecipe,
                fluidMachineRecipe
        );
    }

    private ParsedInput deserializeInput(JsonObject obj) {
        String type = GsonHelper.getAsString(obj, "type");
        int amount = GsonHelper.getAsInt(obj, "amount", 1);
        boolean toFluidRecipe = GsonHelper.getAsBoolean(obj, "toFluidRecipe", false);

        switch (type) {
            case "item":
                {
                    String itemId = GsonHelper.getAsString(obj, "id");

                    ItemStack stack = new ItemStack(
                            ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemId)),
                            amount
                    );

                    applyNBT(stack, obj);

                    IInputItemStack input = new InputItemStack(stack)
                            .setToFluid(toFluidRecipe);

                    return new ParsedInput(input, null, toFluidRecipe);
                }

            case "tag":
                {
                    String tagId = GsonHelper.getAsString(obj, "id");

                    IInputItemStack input = new InputOreDict(tagId, amount)
                            .setToFluid(toFluidRecipe);

                    return new ParsedInput(input, null, toFluidRecipe);
                }

            case "fluid":
                {
                    String fluidId = GsonHelper.getAsString(obj, "id");

                    FluidStack fluid = new FluidStack(
                            ForgeRegistries.FLUIDS.getValue(new ResourceLocation(fluidId)),
                            amount
                    );

                    applyNBT(fluid, obj);

                    IInputItemStack marker = new InputFluidStack(fluid)
                            .setToFluid(toFluidRecipe);

                    return new ParsedInput(marker, fluid, toFluidRecipe);
                }

            case "empty":
                {
                    IInputItemStack input = InputItemStack.EMPTY.setToFluid(toFluidRecipe);
                    return new ParsedInput(input, null, toFluidRecipe);
                }

            case "empty_fluid":
                {
                    FluidStack fluid = FluidStack.EMPTY;

                    IInputItemStack marker = new InputFluidStack(fluid)
                            .setToFluid(toFluidRecipe);

                    return new ParsedInput(marker, fluid, toFluidRecipe);
                }

            default:
                throw new IllegalArgumentException("Unknown input type: " + type);
        }
    }

    private ParsedInput deserializeOutput(JsonObject obj) {
        return deserializeInput(obj);
    }

    private static void applyNBT(ItemStack stack, JsonObject obj) {
        if (stack == null || !obj.has("nbt") || !obj.get("nbt").isJsonObject()) {
            return;
        }

        try {
            CompoundTag tag = TagParser.parseTag(
                    obj.getAsJsonObject("nbt").toString()
            );

            stack.setTag(tag);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Failed to parse item NBT: " + obj.get("nbt"),
                    e
            );
        }
    }

    private static void applyNBT(FluidStack fluid, JsonObject obj) {
        if (fluid == null || !obj.has("nbt") || !obj.get("nbt").isJsonObject()) {
            return;
        }

        try {
            CompoundTag tag = TagParser.parseTag(
                    obj.getAsJsonObject("nbt").toString()
            );

            fluid.setTag(tag);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Failed to parse fluid NBT: " + obj.get("nbt"),
                    e
            );
        }
    }

    @Override
    public IndustrialRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
        CustomPacketBuffer packetBuffer = new CustomPacketBuffer(buf);

        try {
            String recipeType = packetBuffer.readString();
            boolean isFluid = packetBuffer.readBoolean();
            boolean hasRecipe = packetBuffer.readBoolean();
            boolean hasFluidRecipe = packetBuffer.readBoolean();

            BaseMachineRecipe baseMachineRecipe = null;
            BaseFluidMachineRecipe fluidMachineRecipe = null;

            if (hasRecipe) {
                baseMachineRecipe = (BaseMachineRecipe) DecoderHandler.decode(packetBuffer);
            }

            if (hasFluidRecipe) {
                fluidMachineRecipe = (BaseFluidMachineRecipe) DecoderHandler.decode(packetBuffer);
            }

            return new IndustrialRecipe(
                    id,
                    recipeType,
                    isFluid,
                    baseMachineRecipe,
                    fluidMachineRecipe
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void toNetwork(FriendlyByteBuf buf, IndustrialRecipe recipe) {
        CustomPacketBuffer packetBuffer = new CustomPacketBuffer(buf);

        try {
            packetBuffer.writeString(recipe.getRecipeName());
            packetBuffer.writeBoolean(recipe.isFluid());
            packetBuffer.writeBoolean(recipe.getRecipe() != null);
            packetBuffer.writeBoolean(recipe.getFluidRecipe() != null);
            try {
                if (recipe.getRecipe() != null) {
                    EncoderHandler.encode(packetBuffer, recipe.getRecipe());
                }
            } catch (NullPointerException | IOException e) {
                throw new RuntimeException(e);
            }
            try {
                if (recipe.getFluidRecipe() != null) {
                    EncoderHandler.encode(packetBuffer, recipe.getFluidRecipe());
                }
            } catch (NullPointerException | IOException e) {
                throw new RuntimeException(e);
            }
        } catch (NullPointerException e) {
            throw new RuntimeException(e);
        }
    }
}
