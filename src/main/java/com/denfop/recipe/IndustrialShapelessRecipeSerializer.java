package com.denfop.recipe;

import com.denfop.api.crafting.BaseShapelessRecipe;
import com.denfop.network.packet.CustomPacketBuffer;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;


public final class IndustrialShapelessRecipeSerializer {
    public static final StreamCodec<RegistryFriendlyByteBuf, BaseShapelessRecipe> STREAM_CODEC = StreamCodec.of(IndustrialShapelessRecipeSerializer::toNetwork, IndustrialShapelessRecipeSerializer::fromNetwork);
    private static final MapCodec<BaseShapelessRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(BaseShapelessRecipe::group),
            CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(BaseShapelessRecipe::category),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(BaseShapelessRecipe::getOutputTemplate),
            Ingredient.CODEC.listOf(1, 9).fieldOf("ingredients").forGetter(BaseShapelessRecipe::getIngredients)
    ).apply(instance, (group, category, result, ingredients) -> new BaseShapelessRecipe(
            result, ingredients.stream().map(CraftingIngredients::defer).toList(), group, category)));

    private static BaseShapelessRecipe fromNetwork(RegistryFriendlyByteBuf pBuffer) {
        return BaseShapelessRecipe.create(new CustomPacketBuffer(pBuffer));
    }

    private static void toNetwork(RegistryFriendlyByteBuf p_320738_, BaseShapelessRecipe p_320586_) {
        p_320586_.toNetwork(p_320738_);
    }

    private IndustrialShapelessRecipeSerializer() {
    }

    public static RecipeSerializer<BaseShapelessRecipe> create() {
        return new RecipeSerializer<>(CODEC, STREAM_CODEC);
    }
}
