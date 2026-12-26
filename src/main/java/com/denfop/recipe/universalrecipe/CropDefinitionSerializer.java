package com.denfop.recipe.universalrecipe;
import com.google.gson.*;
import com.mojang.serialization.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class CropDefinitionSerializer implements RecipeSerializer<CropDefinitionRecipe> {
    private static final MapCodec<CropDefinitionRecipe> CODEC = Codec.PASSTHROUGH.fieldOf("definition").xmap(
        value -> new CropDefinitionRecipe(value.convert(JsonOps.INSTANCE).getValue().getAsJsonObject()),
        recipe -> new Dynamic<>(JsonOps.INSTANCE, recipe.definition()));
    private static final StreamCodec<RegistryFriendlyByteBuf, CropDefinitionRecipe> STREAM = StreamCodec.of(
        (buf, recipe) -> buf.writeUtf(recipe.definition().toString(), 32767),
        buf -> new CropDefinitionRecipe(JsonParser.parseString(buf.readUtf(32767)).getAsJsonObject()));
    @Override
    public MapCodec<CropDefinitionRecipe> codec() {
        return CODEC;
    }
    @Override
    public StreamCodec<RegistryFriendlyByteBuf, CropDefinitionRecipe> streamCodec() {
        return STREAM;
    }
}
