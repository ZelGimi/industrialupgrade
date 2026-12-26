package com.denfop.recipe.universalrecipe;

import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.RecipeInputTemplate;
import com.google.common.collect.Lists;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.ArrayList;
import java.util.List;

public final class SpaceBodySerializer {

    public static final MapCodec<SpaceBodyRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("body").forGetter(SpaceBodyRecipe::bodyName),
            Codec.INT.fieldOf("percent").forGetter(SpaceBodyRecipe::percent),
            Codec.INT.fieldOf("chance").forGetter(SpaceBodyRecipe::chance),
            Codec.STRING.fieldOf("roverType").forGetter(SpaceBodyRecipe::typeRover),
            Codec.STRING.optionalFieldOf("operationType", "").forGetter(SpaceBodyRecipe::typeOperation),
            RecipeInputTemplate.CODEC.listOf().fieldOf("inputs")
                    .forGetter(recipe -> recipe.getInputs().stream().map(input -> RecipeInputTemplate.of(input, false)).toList())
    ).apply(instance, (body, percent, chance, rover, operation, templates) ->
            new SpaceBodyRecipe(body, percent, chance, rover, operation, Lists.transform(templates, RecipeInputTemplate::create))));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpaceBodyRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, recipe) -> {
                buf.writeUtf(recipe.bodyName);
                buf.writeVarInt(recipe.percent);
                buf.writeVarInt(recipe.chance);
                buf.writeUtf(recipe.roverType);
                buf.writeUtf(recipe.operationType);
                buf.writeVarInt(recipe.input.size());
                for (IInputItemStack input : recipe.input) {
                    var template = RecipeInputTemplate.of(input, false);
                    buf.writeUtf(template.type());
                    buf.writeUtf(template.id().toString());
                    buf.writeVarInt(template.amount());
                }
            },
            buf -> {
                String body = buf.readUtf();
                int percent = buf.readVarInt();
                int chance = buf.readVarInt();
                String rover = buf.readUtf();
                String operation = buf.readUtf();
                int count = buf.readVarInt();
                List<IInputItemStack> inputs = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    var template = new RecipeInputTemplate(buf.readUtf(), Identifier.parse(buf.readUtf()), buf.readVarInt());
                    inputs.add(template.create());
                }
                return new SpaceBodyRecipe(body, percent, chance, rover, operation, inputs);
            });

    private SpaceBodySerializer() {}

    public static RecipeSerializer<SpaceBodyRecipe> create() {
        return new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);
    }
}
