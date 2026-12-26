package com.denfop.render.bee;

import com.denfop.Constants;
import com.denfop.api.bee.BeeRegistryData;
import com.denfop.api.crop.LegacySpeciesIds;
import com.denfop.datacomponent.DataComponentsInit;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.cuboid.ItemModelGenerator;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class BeeJarItemModel implements ItemModel {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "bee_jar");
    private static final ModelDebugName DEBUG_NAME = () -> ID.toString();

    private final ItemModel base;
    private final ItemModel legacy;
    private final ModelBaker baker;
    private final ItemTransforms transforms;
    private final Matrix4fc transformation;
    private final Map<Identifier, Optional<ItemModel>> models = new HashMap<>();
    private Map<Integer, Identifier> knownTextures = Map.of();

    private BeeJarItemModel(ItemModel base, ItemModel legacy, ModelBaker baker, ItemTransforms transforms,
            Matrix4fc transformation) {
        this.base = base;
        this.legacy = legacy;
        this.baker = baker;
        this.transforms = transforms;
        this.transformation = transformation;
    }

    @Override
    public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver,
            ItemDisplayContext display, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        var textures = BeeRegistryData.itemTextures();
        if (knownTextures != textures) {
            models.clear();
            knownTextures = textures;
        }
        int beeId = stack.getOrDefault(DataComponentsInit.BEE, 0);
        Identifier texture = textures.get(beeId);
        ItemModel fallback = beeId >= 1 && beeId <= LegacySpeciesIds.beeCount() ? legacy : base;
        ItemModel model = texture == null ? fallback : models.computeIfAbsent(texture, this::bakeSprite).orElse(fallback);
        model.update(output, stack, resolver, display, level, owner, seed);
    }

    private Optional<ItemModel> bakeSprite(Identifier texture) {
        Material.Baked material = baker.materials().get(new Material(texture), DEBUG_NAME);
        if (material.sprite().contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
            return Optional.empty();
        }
        var properties = new ModelRenderProperties(false, material, transforms);
        var quads = baker.compute(new ItemModelGenerator.ItemLayerKey(material, BlockModelRotation.IDENTITY, 0));
        return Optional.of(new CuboidItemModelWrapper(List.of(), quads, properties, transformation));
    }

    public record Unbaked(Identifier base, ItemModel.Unbaked legacy) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("base").forGetter(Unbaked::base),
                ItemModels.CODEC.fieldOf("legacy").forGetter(Unbaked::legacy)
        ).apply(instance, Unbaked::new));

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            resolver.markDependency(base);
            legacy.resolveDependencies(resolver);
        }

        @Override
        public ItemModel bake(BakingContext context, Matrix4fc transformation) {
            var baker = context.blockModelBaker();
            var fallback = new CuboidItemModelWrapper.Unbaked(base, Optional.empty(), List.of())
                    .bake(context, transformation);
            return new BeeJarItemModel(fallback, legacy.bake(context, transformation), baker,
                    baker.getModel(base).getTopTransforms(), transformation);
        }
    }
}
