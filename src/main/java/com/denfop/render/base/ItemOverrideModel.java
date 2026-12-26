package com.denfop.render.base;

import com.denfop.Constants;
import com.denfop.client.IndustrialItemProperty;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ItemOverrideModel(ItemModel.Unbaked base, List<Variant> variants) implements ItemModel.Unbaked {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "item_overrides");
    public static final MapCodec<ItemOverrideModel> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
            ItemModels.CODEC.fieldOf("base").forGetter(ItemOverrideModel::base),
            Variant.CODEC.listOf().fieldOf("overrides").forGetter(ItemOverrideModel::variants)
    ).apply(builder, ItemOverrideModel::new));

    public ItemOverrideModel {
        variants = List.copyOf(variants);
    }

    public record Variant(Map<String, Float> thresholds, ItemModel.Unbaked model) {
        private static final Codec<Variant> CODEC = RecordCodecBuilder.create(builder -> builder.group(
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).fieldOf("predicate").forGetter(Variant::thresholds),
                ItemModels.CODEC.fieldOf("model").forGetter(Variant::model)
        ).apply(builder, Variant::new));

        public Variant {
            thresholds = Map.copyOf(thresholds);
        }
    }

    @Override
    public MapCodec<ItemOverrideModel> type() {
        return CODEC;
    }

    @Override
    public void resolveDependencies(ResolvableModel.Resolver resolver) {
        base.resolveDependencies(resolver);
        variants.forEach(variant -> variant.model.resolveDependencies(resolver));
    }

    @Override
    public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
        var baseModel = base.bake(context, transformation);
        List<BakedVariant> models = variants.stream().map(variant -> {
            var thresholds = new LinkedHashMap<IndustrialItemProperty, Float>();
            variant.thresholds.forEach((name, threshold) -> thresholds.put(new IndustrialItemProperty(name), threshold));
            return new BakedVariant(thresholds, variant.model.bake(context, transformation));
        }).toList();

        return (output, stack, resolver, display, level, owner, seed) -> {
            output.appendModelIdentityElement(this);

            for (int i = models.size() - 1; i >= 0; i--) {
                BakedVariant variant = models.get(i);
                if (variant.matches(stack, level, owner, seed)) {
                    variant.model.update(output, stack, resolver, display, level, owner, seed);
                    return;
                }
            }
            baseModel.update(output, stack, resolver, display, level, owner, seed);
        };
    }

    private record BakedVariant(Map<IndustrialItemProperty, Float> thresholds, ItemModel model) {
        private boolean matches(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            for (var entry : thresholds.entrySet()) {
                if (!(entry.getKey().get(stack, level, owner, seed) >= entry.getValue())) {
                    return false;
                }
            }
            return true;
        }
    }
}
