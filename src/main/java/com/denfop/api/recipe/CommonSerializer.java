package com.denfop.api.recipe;

import com.denfop.componets.Fluids;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputFluidStack;
import com.denfop.recipe.InputItemStack;
import com.denfop.recipe.InputOreDict;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.fluids.FluidStack;

import java.io.IOException;
import java.util.*;

public class CommonSerializer implements RecipeSerializer<IndustrialRecipe> {
    public static final CommonSerializer INSTANCE = new CommonSerializer();

    public static final MapCodec<IndustrialRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(builder -> {
        Codec<IInputItemStack> singleInputCodec = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.fieldOf("type").forGetter(i -> i instanceof InputFluidStack ? "fluid" : i instanceof InputItemStack
                ? "item" : "tag"),
                ResourceLocation.CODEC.fieldOf("id").forGetter(i -> BuiltInRegistries.ITEM.getKey(i.getInputs().get(0).getItem())),
                Codec.INT.fieldOf("amount").orElse(1).forGetter(i -> i.getInputs().get(0).getCount()),
                DataComponentPatch.CODEC
                        .optionalFieldOf("components", DataComponentPatch.EMPTY)
                        .forGetter(i -> i instanceof InputFluidStack fluidStack
                                ? fluidStack.getFluid().getComponentsPatch()
                                : i.getInputs().get(0).getComponentsPatch()),
                Codec.BOOL.optionalFieldOf("toFluidRecipe", false).forGetter(i -> false)
        ).apply(inst,(type, id, amt, componentPatch, toFluid) -> switch (type) {
            case "fluid" ->
                    (new InputFluidStack(new FluidStack(Holder.direct(BuiltInRegistries.FLUID.get(id)), amt,
                    componentPatch))).setToFluid(toFluid);
            case "tag" -> new InputOreDict(id.getNamespace() + ":" + id.getPath(), amt).setToFluid(toFluid);
            case "empty" -> InputItemStack.EMPTY;
            case "empty_fluid" -> new InputFluidStack(Fluids.EMPTY).setToFluid(toFluid);
            case null, default ->
                    new InputItemStack(new ItemStack(Holder.direct(BuiltInRegistries.ITEM.get(id)), amt, componentPatch))
                    .setToFluid(toFluid);
        }));

        return builder.group(
                Codec.STRING.fieldOf("type").forGetter(IndustrialRecipe::getRecipeName),
                Codec.BOOL.optionalFieldOf("isFluidRecipe", false).forGetter(IndustrialRecipe::isFluid),
                Codec.list(singleInputCodec).fieldOf("inputs").forGetter(k -> List.of(InputItemStack.EMPTY)),
                Codec.list(singleInputCodec).fieldOf("outputs").forGetter(k -> List.of(InputItemStack.EMPTY)),
                Codec.unboundedMap(Codec.STRING, Codec.either(Codec.STRING, Codec.DOUBLE))
                        .xmap(
                                m -> {
                                    Map<String, Object> res = new java.util.HashMap<>();
                                    m.forEach((k, v) -> res.put(k, v.map(left -> left, right -> right)));
                                    return res;
        },
                                m -> {
                                    Map<String, com.mojang.datafixers.util.Either<String, Double>> enc = new java.util.HashMap<>();
                                    m.forEach((k, v) -> {
                                        if (v instanceof String)
                    enc.put(k, com.mojang.datafixers.util.Either.left((String) v));
                                        else if (v instanceof Number)
                    enc.put(k, com.mojang.datafixers.util.Either.right(((Number) v).doubleValue()));
            });
                                    return enc;
        }
                        ).optionalFieldOf("params", new HashMap<>()).forGetter(k -> new HashMap<String, Object>())
        ).apply(builder,(recipeType, isFluidRecipe, inputs1, outputs1, params) -> {
            List<IInputItemStack> inputItemStacksBaseRecipe = new ArrayList<>();
            List<InputFluidStack> inputFluidStacksBaseRecipe = new ArrayList<>();
            List<IInputItemStack> inputItemStacksFluidRecipe = new ArrayList<>();
            List<InputFluidStack> inputFluidStacksFluidRecipe = new ArrayList<>();
            List<IInputItemStack> outputItemStacksBaseRecipe = new ArrayList<>();
            List<InputFluidStack> outputFluidStacksBaseRecipe = new ArrayList<>();
            List<IInputItemStack> outputItemStacksFluidRecipe = new ArrayList<>();
            List<InputFluidStack> outputFluidStacksFluidRecipe = new ArrayList<>();
            for (IInputItemStack o : inputs1) {
                if (!o.isToFluid()) {
                    if (o instanceof InputFluidStack inputFluidStack) {
                        inputFluidStacksBaseRecipe.add(inputFluidStack);
                    } else {
                        inputItemStacksBaseRecipe.add(o);
                    }
                } else {
                    if (o instanceof InputFluidStack inputFluidStack) {
                        inputFluidStacksFluidRecipe.add(inputFluidStack);
                    } else {
                        inputItemStacksFluidRecipe.add(o);
                    }
                }
            }
            for (IInputItemStack o : outputs1) {
                if (!o.isToFluid()) {
                    if (o instanceof InputFluidStack inputFluidStack) {
                        outputFluidStacksBaseRecipe.add(inputFluidStack);
                    } else {
                        outputItemStacksBaseRecipe.add(o);
                    }
                } else {
                    if (o instanceof InputFluidStack inputFluidStack) {
                        outputFluidStacksFluidRecipe.add(inputFluidStack);
                    } else {
                        outputItemStacksFluidRecipe.add(o);
                    }
                }
            }
            CompoundTag compoundTag = new CompoundTag();
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                if (entry.getValue() instanceof Boolean) {
                    compoundTag.putBoolean(entry.getKey(),(Boolean) entry.getValue());
                }
                if (entry.getValue() instanceof Number) {
                    compoundTag.putDouble(entry.getKey(),((Number) entry.getValue()).doubleValue());
                }
                if (entry.getValue() instanceof String) {
                    compoundTag.putString(entry.getKey(),((String) entry.getValue()));
                }
            }
            BaseMachineRecipe baseMachineRecipe = null;
            BaseFluidMachineRecipe fluidMachineRecipe = null;
            if (!inputItemStacksBaseRecipe.isEmpty() || !inputFluidStacksBaseRecipe.isEmpty()) {
                Input input = null;
                if (!inputItemStacksBaseRecipe.isEmpty() && inputFluidStacksBaseRecipe.isEmpty()) {
                    input = new Input(inputItemStacksBaseRecipe);
                } else if (!inputItemStacksBaseRecipe.isEmpty()) {
                    input = new Input(inputFluidStacksBaseRecipe.get(0).getFluid(), inputItemStacksBaseRecipe);
                }
                if (input == null)
                    System.out.println(recipeType);
                RecipeOutput recipeOutput =
                        new RecipeOutput(
                                compoundTag, outputItemStacksBaseRecipe.isEmpty() ? Collections.singletonList(InputItemStack
                        .EMPTY) : outputItemStacksBaseRecipe,
                                true
                        );
                baseMachineRecipe = new BaseMachineRecipe(input, recipeOutput);
            }
            if (isFluidRecipe) {
                InputFluid input;
                List<FluidStack> fluidStacks = new ArrayList<>();
                for (InputFluidStack inputItemStack : inputFluidStacksFluidRecipe) {
                    fluidStacks.add(inputItemStack.getFluid());
                }
                if (!inputItemStacksFluidRecipe.isEmpty()) {
                    input = new InputFluid(inputItemStacksFluidRecipe.get(0), fluidStacks);
                } else {
                    input = new InputFluid(fluidStacks);
                }
                List<FluidStack> outputFluidStacks = new ArrayList<>();
                for (InputFluidStack inputItemStack : outputFluidStacksFluidRecipe) {
                    outputFluidStacks.add(inputItemStack.getFluid());
                }
                RecipeOutput recipeOutput =
                        new RecipeOutput(
                                compoundTag, outputItemStacksFluidRecipe.isEmpty() ? Collections.singletonList(InputItemStack
                        .EMPTY) : outputItemStacksFluidRecipe,
                                true
                        );
                fluidMachineRecipe = new BaseFluidMachineRecipe(input, recipeOutput, outputFluidStacks);
            }
            return new IndustrialRecipe(
                    recipeType,
                    fluidMachineRecipe != null,
                    baseMachineRecipe, fluidMachineRecipe
            );
        });
    });

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            IndustrialRecipe
            > STREAM_CODEC =
            StreamCodec.of(
                    CommonSerializer::toNetwork,
                    CommonSerializer::fromNetwork
            );

    private static IndustrialRecipe fromNetwork(
            RegistryFriendlyByteBuf buf
    ) {
        CustomPacketBuffer packetBuffer =
                new CustomPacketBuffer(buf);

        try {
            String recipeType =
                    packetBuffer.readString();

            boolean isFluid =
                    packetBuffer.readBoolean();
            boolean hasRecipe =
                    packetBuffer.readBoolean();
            boolean hasFluidRecipe =
                    packetBuffer.readBoolean();
            BaseMachineRecipe baseMachineRecipe = null;
            BaseFluidMachineRecipe fluidMachineRecipe = null;
            if (hasRecipe)
                baseMachineRecipe =
                        (BaseMachineRecipe)
                                DecoderHandler.decode(
                                        packetBuffer
                                );
            if (hasFluidRecipe)
                fluidMachineRecipe =
                        (BaseFluidMachineRecipe)
                                DecoderHandler.decode(
                                        packetBuffer
                                );

            return new IndustrialRecipe(
                    recipeType,
                    isFluid,
                    baseMachineRecipe, fluidMachineRecipe
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void toNetwork(
            RegistryFriendlyByteBuf buf,
            IndustrialRecipe recipe
    ) {
        CustomPacketBuffer packetBuffer =
                new CustomPacketBuffer(buf);

        try {
            packetBuffer.writeString(
                    recipe.getRecipeName()
            );

            packetBuffer.writeBoolean(
                    recipe.isFluid()
            );
            packetBuffer.writeBoolean(
                    recipe.getRecipe() != null
            );
            packetBuffer.writeBoolean(
                    recipe.getFluidRecipe() != null
            );
            if (recipe.getRecipe() != null)
                EncoderHandler.encode(
                        packetBuffer,
                        recipe.getRecipe()
                );

            if (recipe.getFluidRecipe() != null)
                EncoderHandler.encode(
                        packetBuffer,
                        recipe.getFluidRecipe()
                );
        } catch (NullPointerException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public MapCodec<IndustrialRecipe> codec() {
        return MAP_CODEC;
    }

    @Override
    public StreamCodec<
            RegistryFriendlyByteBuf,
            IndustrialRecipe
            > streamCodec() {
        return STREAM_CODEC;
    }
}
