package com.denfop.recipe.universalrecipe;
import com.google.gson.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class CropDefinitionSerializer implements RecipeSerializer<CropDefinitionRecipe> {
    @Override
    public CropDefinitionRecipe fromJson(ResourceLocation id, JsonObject json) {
        return new CropDefinitionRecipe(id, json.getAsJsonObject("definition"));
    }
    @Override
    public CropDefinitionRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
        return new CropDefinitionRecipe(id, JsonParser.parseString(buf.readUtf(32767)).getAsJsonObject());
    }
    @Override
    public void toNetwork(FriendlyByteBuf buf, CropDefinitionRecipe recipe) {
        buf.writeUtf(recipe.definition().toString(), 32767);
    }
}
