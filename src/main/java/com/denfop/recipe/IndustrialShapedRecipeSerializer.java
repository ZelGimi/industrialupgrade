package com.denfop.recipe;

import com.denfop.api.crafting.BaseRecipe;
import com.denfop.api.crafting.PartRecipe;
import com.denfop.api.crafting.RecipeGrid;
import com.denfop.network.packet.CustomPacketBuffer;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.ArrayList;
import java.util.List;

public final class IndustrialShapedRecipeSerializer {
    public static final MapCodec<BaseRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(BaseRecipe::group),
            CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(BaseRecipe::category),
            ShapedRecipePattern.MAP_CODEC.forGetter(BaseRecipe::getPattern),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(BaseRecipe::getOutputTemplate),
            Codec.BOOL.optionalFieldOf("show_notification", false).forGetter(BaseRecipe::showNotification)
    ).apply(instance, (group, category, pattern, result, show) -> {
        ShapedRecipePattern.Data data = pattern.getData().orElseThrow();
        RecipeGrid grid = new RecipeGrid(new ArrayList<>(data.pattern()));
        List<PartRecipe> parts = new ArrayList<>();
        data.key().forEach((symbol, ingredient) ->
                parts.add(new PartRecipe(symbol.toString(), CraftingIngredients.defer(ingredient))));
        return new BaseRecipe(group, category, result, grid, parts, show);
    }));

    public static final StreamCodec<RegistryFriendlyByteBuf, BaseRecipe> STREAM_CODEC = StreamCodec.of(IndustrialShapedRecipeSerializer::toNetwork, IndustrialShapedRecipeSerializer::fromNetwork);



    private static BaseRecipe fromNetwork(RegistryFriendlyByteBuf pBuffer) {
        return BaseRecipe.create(new CustomPacketBuffer(pBuffer));
    }

    private static void toNetwork(RegistryFriendlyByteBuf p_320738_, BaseRecipe p_320586_) {
        p_320586_.toNetwork(p_320738_);
    }

    private IndustrialShapedRecipeSerializer() {
    }

    public static RecipeSerializer<BaseRecipe> create() {
        return new RecipeSerializer<>(CODEC, STREAM_CODEC);
    }
}
