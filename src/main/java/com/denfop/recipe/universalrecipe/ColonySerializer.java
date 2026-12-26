package com.denfop.recipe.universalrecipe;

import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputFluidStack;
import com.denfop.recipe.InputItemStack;
import com.denfop.recipe.InputOreDict;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

public class ColonySerializer implements RecipeSerializer<ColonyRecipe> {
    public static final ColonySerializer INSTANCE = new ColonySerializer();

    private static final Codec<IInputItemStack> INPUT_CODEC =
            RecordCodecBuilder.create(instance -> instance.group(

                    Codec.STRING
                            .fieldOf("type")
                            .forGetter(input -> {
                                if (input instanceof InputFluidStack) {
                                    return "fluid";
        }

                                if (input instanceof InputOreDict) {
                                    return "tag";
        }

                                return "item";
    }),

                    ResourceLocation.CODEC
                            .fieldOf("id")
                            .forGetter(input -> {
                                if (input instanceof InputFluidStack fluid) {
                                    return BuiltInRegistries.FLUID.getKey(
                                            fluid.getFluid().getFluid()
                                    );
        }

                                if (input instanceof InputOreDict ore) {
                                    return ore.getTag().location();
        }

                                if (input instanceof InputItemStack item) {
                                    return BuiltInRegistries.ITEM.getKey(
                                            item.input.getItem()
                                    );
        }

                                throw new IllegalArgumentException(
                                        "Unknown input type: " + input
                                );
    }),

                    Codec.INT
                            .fieldOf("amount")
                            .orElse(1)
                            .forGetter(input ->
                                    input.getInputs()
                                            .get(0)
                                            .getCount()
                            )

            ).apply(instance,(type, id, amount) -> {
                switch (type) {
            case "item" -> {
                        return new InputItemStack(
                                new ItemStack(
                                        BuiltInRegistries.ITEM.get(id),
                                        amount
                                )
                        );
            }

            case "fluid" -> {
                        return new InputFluidStack(
                                new FluidStack(
                                        BuiltInRegistries.FLUID.get(id),
                                        amount
                                )
                        );
            }

            case "tag" -> {
                        return new InputOreDict(
                                id.toString(),
                                amount
                        );
            }

            default -> throw new IllegalArgumentException(
                            "Unknown input type: " + type
                    );
        }
    }));

    private static final Codec<InputWithLevel> INPUT_WITH_LEVEL_CODEC =
            RecordCodecBuilder.create(instance -> instance.group(

                    Codec.STRING
                            .fieldOf("type")
                            .forGetter(InputWithLevel::getType),

                    ResourceLocation.CODEC
                            .fieldOf("id")
                            .forGetter(InputWithLevel::getId),

                    Codec.INT
                            .fieldOf("amount")
                            .orElse(1)
                            .forGetter(InputWithLevel::getAmount),

                    Codec.INT
                            .fieldOf("level")
                            .forGetter(InputWithLevel::getLevel)

            ).apply(
                    instance,
                    InputWithLevel::new
            ));

    public static final MapCodec<ColonyRecipe> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance -> instance.group(

                    Codec.STRING
                            .fieldOf("body")
                            .forGetter(recipe -> recipe.bodyName),

                    Codec.list(INPUT_WITH_LEVEL_CODEC)
                            .fieldOf("inputs")
                            .forGetter(recipe -> {
                                List<InputWithLevel> result =
                                        new ArrayList<>();

                                for (int i = 0; i < recipe.input.size(); i++) {
                                    IInputItemStack input =
                                            recipe.input.get(i);

                                    int level =
                                            recipe.level.get(i);

                                    result.add(
                                            new InputWithLevel(
                                                    input,
                                                    level
                                            )
                                    );
        }

                                return result;
    })

            ).apply(instance,(bodyName, inputs) -> {
                List<IInputItemStack> input =
                        new ArrayList<>();

                List<Integer> levels =
                        new ArrayList<>();

                for (InputWithLevel value : inputs) {
                    input.add(value.toInput());

                    levels.add(value.getLevel());
        }

                return new ColonyRecipe(
                        bodyName,
                        input,
                        levels
                );
    }));

    public static final StreamCodec<RegistryFriendlyByteBuf, ColonyRecipe> STREAM_CODEC =
            StreamCodec.of(

                    (buf, recipe) -> {
                        buf.writeUtf(recipe.bodyName);

                        buf.writeVarInt(recipe.input.size());

                        for (int i = 0; i < recipe.input.size(); i++) {
                            IInputItemStack input =
                                    recipe.input.get(i);

                            buf.writeVarInt(
                                    recipe.level.get(i)
                            );

                            if (input instanceof InputItemStack stack) {
                                buf.writeUtf("item");

                                buf.writeResourceLocation(
                                        BuiltInRegistries.ITEM.getKey(
                                                stack.input.getItem()
                                        )
                                );

                                buf.writeVarInt(
                                        stack.input.getCount()
                                );
            }

                            else if (input instanceof InputFluidStack fluid) {
                                buf.writeUtf("fluid");

                                buf.writeResourceLocation(
                                        BuiltInRegistries.FLUID.getKey(
                                                fluid.getFluid().getFluid()
                                        )
                                );

                                buf.writeVarInt(
                                        fluid.getFluid().getAmount()
                                );
            }

                            else if (input instanceof InputOreDict ore) {
                                buf.writeUtf("tag");

                                buf.writeResourceLocation(
                                        ore.getTag().location()
                                );

                                buf.writeVarInt(
                                        ore.getInputs()
                                                .get(0)
                                                .getCount()
                                );
            }

                            else {
                                throw new IllegalArgumentException(
                                        "Unknown input type: " + input
                                );
            }
        }
    },

                    buf -> {
                        String bodyName =
                                buf.readUtf();

                        int inputSize =
                                buf.readVarInt();

                        List<IInputItemStack> input =
                                new ArrayList<>();

                        List<Integer> levels =
                                new ArrayList<>();

                        for (int i = 0; i < inputSize; i++) {
                            int level =
                                    buf.readVarInt();

                            levels.add(level);

                            String type =
                                    buf.readUtf();

                            ResourceLocation id =
                                    buf.readResourceLocation();

                            int amount =
                                    buf.readVarInt();

                            switch (type) {
                case "item" -> {
                                    input.add(
                                            new InputItemStack(
                                                    new ItemStack(
                                                            BuiltInRegistries.ITEM.get(id),
                                                            amount
                                                    )
                                            )
                                    );
                }

                case "fluid" -> {
                                    input.add(
                                            new InputFluidStack(
                                                    new FluidStack(
                                                            BuiltInRegistries.FLUID.get(id),
                                                            amount
                                                    )
                                            )
                                    );
                }

                case "tag" -> {
                                    input.add(
                                            new InputOreDict(
                                                    id.toString(),
                                                    amount
                                            )
                                    );
                }

                default -> throw new IllegalArgumentException(
                                        "Unknown input type: " + type
                                );
            }
        }

                        return new ColonyRecipe(
                                bodyName,
                                input,
                                levels
                        );
    }
            );

    @Override
    public MapCodec<ColonyRecipe> codec() {
        return MAP_CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, ColonyRecipe> streamCodec() {
        return STREAM_CODEC;
    }

    private static class InputWithLevel {
        private final String type;
        private final ResourceLocation id;
        private final int amount;
        private final int level;

        public InputWithLevel(
                String type,
                ResourceLocation id,
                int amount,
                int level
        ) {
            this.type = type;
            this.id = id;
            this.amount = amount;
            this.level = level;
        }

        public InputWithLevel(
                IInputItemStack input,
                int level
        ) {
            this.type = getInputType(input);
            this.id = getInputId(input);
            this.amount =
                    input.getInputs()
                            .get(0)
                            .getCount();

            this.level = level;
        }

        public String getType() {
            return type;
        }

        public ResourceLocation getId() {
            return id;
        }

        public int getAmount() {
            return amount;
        }

        public int getLevel() {
            return level;
        }

        public IInputItemStack toInput() {
            switch (type) {
                case "item" -> {
                    return new InputItemStack(
                            new ItemStack(
                                    BuiltInRegistries.ITEM.get(id),
                                    amount
                            )
                    );
                }

                case "fluid" -> {
                    return new InputFluidStack(
                            new FluidStack(
                                    BuiltInRegistries.FLUID.get(id),
                                    amount
                            )
                    );
                }

                case "tag" -> {
                    return new InputOreDict(
                            id.toString(),
                            amount
                    );
                }

                default -> throw new IllegalArgumentException(
                        "Unknown input type: " + type
                );
            }
        }

        private static String getInputType(
                IInputItemStack input
        ) {
            if (input instanceof InputFluidStack) {
                return "fluid";
            }

            if (input instanceof InputOreDict) {
                return "tag";
            }

            return "item";
        }

        private static ResourceLocation getInputId(
                IInputItemStack input
        ) {
            if (input instanceof InputFluidStack fluid) {
                return BuiltInRegistries.FLUID.getKey(
                        fluid.getFluid().getFluid()
                );
            }

            if (input instanceof InputOreDict ore) {
                return ore.getTag().location();
            }

            if (input instanceof InputItemStack item) {
                return BuiltInRegistries.ITEM.getKey(
                        item.input.getItem()
                );
            }

            throw new IllegalArgumentException(
                    "Unknown input type: " + input
            );
        }
    }
}
