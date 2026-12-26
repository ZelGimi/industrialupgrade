package com.denfop.recipe.universalrecipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;


public final class StarSerializer {

    public static final MapCodec<StarRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(recipe -> recipe.name),
            Codec.STRING.fieldOf("system").forGetter(recipe -> recipe.systemName),
            Codec.STRING.fieldOf("texture").forGetter(recipe -> recipe.texturePath),
            Codec.INT.fieldOf("angle").forGetter(recipe -> recipe.angle),
            Codec.DOUBLE.fieldOf("size").forGetter(recipe -> recipe.size)
    ).apply(instance, (name, systemStr, textureStr, angle, size) -> {

        Identifier texture = Identifier.parse(textureStr);

        return new StarRecipe(name, systemStr, textureStr, angle, size);
    }));
    public static final StreamCodec<RegistryFriendlyByteBuf, StarRecipe> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, recipe -> recipe.name,
                    ByteBufCodecs.STRING_UTF8, recipe -> recipe.systemName,
                    ByteBufCodecs.STRING_UTF8, recipe -> recipe.texturePath,
                    ByteBufCodecs.VAR_INT, recipe -> recipe.angle,
                    ByteBufCodecs.DOUBLE, recipe -> recipe.size,
                    StarRecipe::new
            );


    private StarSerializer() {
    }

    public static RecipeSerializer<StarRecipe> create() {
        return new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);
    }

}
