package com.denfop.recipe.universalrecipe;

import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.RecipeInputTemplate;
import com.google.common.collect.Lists;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.ArrayList;
import java.util.List;

public final class ColonySerializer {

    private record LeveledInput(RecipeInputTemplate template, int level) {
        private static final Codec<LeveledInput> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                RecipeInputTemplate.MAP_CODEC.forGetter(LeveledInput::template),
                Codec.INT.fieldOf("level").forGetter(LeveledInput::level)
        ).apply(instance, LeveledInput::new));
    }

    public static final MapCodec<ColonyRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("body").forGetter(recipe -> recipe.bodyName),
            LeveledInput.CODEC.listOf().fieldOf("inputs").forGetter(recipe -> {
                List<LeveledInput> inputs = new ArrayList<>();
                for (int i = 0; i < recipe.input.size(); i++) {
                    inputs.add(new LeveledInput(RecipeInputTemplate.of(recipe.getInput(i), false), recipe.getLevel(i)));
                }
                return inputs;
            })
    ).apply(instance, (body, inputs) -> new ColonyRecipe(body,
            Lists.transform(inputs, input -> input.template().create()),
            inputs.stream().map(LeveledInput::level).toList())));

    public static final StreamCodec<RegistryFriendlyByteBuf, ColonyRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, recipe) -> {
                buf.writeUtf(recipe.bodyName);
                buf.writeVarInt(recipe.input.size());
                for (int i = 0; i < recipe.input.size(); i++) {
                    buf.writeVarInt(recipe.getLevel(i));
                    var template = RecipeInputTemplate.of(recipe.getInput(i), false);
                    buf.writeUtf(template.type());
                    buf.writeIdentifier(template.id());
                    buf.writeVarInt(template.amount());
                }
            },
            buf -> {
                String body = buf.readUtf();
                int count = buf.readVarInt();
                List<IInputItemStack> inputs = new ArrayList<>();
                List<Integer> levels = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    levels.add(buf.readVarInt());
                    var template = new RecipeInputTemplate(buf.readUtf(), buf.readIdentifier(), buf.readVarInt());
                    inputs.add(template.create());
                }
                return new ColonyRecipe(body, inputs, levels);
            });

    private ColonySerializer() {}

    public static RecipeSerializer<ColonyRecipe> create() {
        return new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);
    }
}
