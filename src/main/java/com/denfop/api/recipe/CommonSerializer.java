package com.denfop.api.recipe;

import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputItemStack;
import com.denfop.recipe.RecipeInputTemplate;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.fluids.FluidStack;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CommonSerializer {

    record RecipeData(String type, boolean isFluid, List<RecipeInputTemplate> inputs, List<RecipeInputTemplate> outputs,
                      Map<String, Either<String, Double>> parameters) {
        private static final MapCodec<RecipeData> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
                Codec.STRING.fieldOf("type").forGetter(RecipeData::type),
                Codec.BOOL.optionalFieldOf("isFluidRecipe", false).forGetter(RecipeData::isFluid),
                RecipeInputTemplate.CODEC.listOf().fieldOf("inputs").forGetter(RecipeData::inputs),
                RecipeInputTemplate.CODEC.listOf().fieldOf("outputs").forGetter(RecipeData::outputs),
                Codec.unboundedMap(Codec.STRING, Codec.either(Codec.STRING, Codec.DOUBLE))
                        .optionalFieldOf("params", Map.of()).forGetter(RecipeData::parameters)
        ).apply(builder, RecipeData::new));

        IndustrialRecipe.RecipeParts createRecipes() {
            CompoundTag metadata = new CompoundTag();
            parameters.forEach((key, value) -> value.ifLeft(text -> metadata.putString(key, text))
                    .ifRight(number -> metadata.putDouble(key, number)));

            var items = new ArrayList<IInputItemStack>();
            var itemOutput = new ArrayList<IInputItemStack>();
            var itemsForFluid = new ArrayList<IInputItemStack>();
            var itemOutputForFluid = new ArrayList<IInputItemStack>();
            var fluids = new ArrayList<FluidStack>();
            var fluidsForFluid = new ArrayList<FluidStack>();
            var fluidOutputs = new ArrayList<FluidStack>();

            for (RecipeInputTemplate input : inputs) {
                if (input.isFluid()) {
                    (input.toFluid() ? fluidsForFluid : fluids).add(input.createFluid());
                } else {
                    (input.toFluid() ? itemsForFluid : items).add(input.create());
                }
            }
            for (RecipeInputTemplate output : outputs) {
                if (output.isFluid()) {
                    if (output.toFluid()) {
                        fluidOutputs.add(output.createFluid());
                    }
                } else {
                    (output.toFluid() ? itemOutputForFluid : itemOutput).add(output.create());
                }
            }

            BaseMachineRecipe solidRecipe = null;
            if (!items.isEmpty() || !fluids.isEmpty()) {
                var input = new Input(fluids.isEmpty() ? null : fluids.getFirst(), items);
                solidRecipe = new BaseMachineRecipe(input, output(metadata, itemOutput));
            }

            BaseFluidMachineRecipe fluidRecipe = null;
            if (isFluid) {
                var input = itemsForFluid.isEmpty() ? new InputFluid(fluidsForFluid)
                        : new InputFluid(itemsForFluid.getFirst(), fluidsForFluid);
                fluidRecipe = new BaseFluidMachineRecipe(input, output(metadata, itemOutputForFluid), fluidOutputs);
            }
            return new IndustrialRecipe.RecipeParts(solidRecipe, fluidRecipe);
        }

        private static RecipeOutput output(CompoundTag metadata, List<IInputItemStack> items) {
            return new RecipeOutput(metadata, items.isEmpty() ? List.of(InputItemStack.EMPTY) : items, true);
        }

        static RecipeData fromRecipes(IndustrialRecipe recipe) {
            var inputs = new ArrayList<RecipeInputTemplate>();
            var outputs = new ArrayList<RecipeInputTemplate>();
            var parameters = new HashMap<String, Either<String, Double>>();

            var solid = recipe.getRecipe();
            if (solid != null) {
                solid.input.getInputs().forEach(item -> inputs.add(RecipeInputTemplate.of(item, false)));
                if (solid.input.getFluidInputs() != null) {
                    solid.input.getFluidInputs().forEach(fluid -> inputs.add(RecipeInputTemplate.of(fluid, false)));
                }
                if (solid.input.hasFluids() && solid.input.getFluid() != null) {
                    inputs.add(RecipeInputTemplate.of(solid.input.getFluid(), false));
                }
                encodeOutput(solid.output, false, outputs, parameters);
            }

            var fluid = recipe.getFluidRecipe();
            if (fluid != null) {
                if (fluid.input.getStack() != null) {
                    inputs.add(RecipeInputTemplate.of(fluid.input.getStack(), true));
                }
                fluid.input.getInputs().forEach(stack -> inputs.add(RecipeInputTemplate.of(stack, true)));
                encodeOutput(fluid.getOutput(), true, outputs, parameters);
                fluid.getOutput_fluid().forEach(stack -> outputs.add(RecipeInputTemplate.of(stack, true)));
            }
            return new RecipeData(recipe.getRecipeName(), recipe.isFluid(), inputs, outputs, parameters);
        }

        private static void encodeOutput(RecipeOutput output, boolean toFluid, List<RecipeInputTemplate> outputs,
                                         Map<String, Either<String, Double>> parameters) {
            if (output == null) {
                return;
            }
            output.inputs.forEach(input -> outputs.add(RecipeInputTemplate.of(input, toFluid)));
            if (output.metadata == null) {
                return;
            }
            for (String key : output.metadata.keySet()) {
                if (output.metadata.get(key) instanceof StringTag text) {
                    parameters.putIfAbsent(key, Either.left(text.value()));
                } else if (output.metadata.get(key) instanceof NumericTag number) {
                    parameters.putIfAbsent(key, Either.right(number.doubleValue()));
                }
            }
        }
    }

    public static final MapCodec<IndustrialRecipe> MAP_CODEC = RecipeData.CODEC.xmap(IndustrialRecipe::new, IndustrialRecipe::recipeData);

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


    private CommonSerializer() {
    }

    public static RecipeSerializer<IndustrialRecipe> create() {
        return new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);
    }
}