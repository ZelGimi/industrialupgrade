package com.denfop.render.crop;

import com.denfop.Constants;
import com.denfop.IUItem;
import com.denfop.api.crop.CropRegistryData;
import com.denfop.api.crop.CropRegistryData.StageVisual;
import com.denfop.blockentity.crop.TileEntityCrop;
import com.denfop.blocks.mechanism.BlockCropEntity;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class CropStageModel extends DelegateBlockStateModel {

    private static final Map<String, String> LEGACY_CROP_TEXTURES = Map.of(
            "beetroots_stage_", "beet_",
            "carrots_stage_", "carrot_",
            "nether_wart_stage_", "nether_wart_",
            "potatoes_stage_", "potato_",
            "stickreed_rubber_", "rubber_reed_",
            "stickreed_", "reed_",
            "wheat_stage_", "wheat_"
    );
    private static final List<Identifier> TEMPLATES = List.of(
            template("crop_0"), template("crop_1"), template("crop_2"));
    private static final StandaloneModelKey<StageGeometry> GEOMETRY =
            new StandaloneModelKey<>(() -> Constants.MOD_ID + ":crop_stage_geometry");

    private final StageGeometry geometry;
    private final Set<String> builtinStates;

    private CropStageModel(BlockStateModel sticks, StageGeometry geometry, Set<String> builtinStates) {
        super(sticks);
        this.geometry = geometry;
        this.builtinStates = builtinStates;
    }

    private static Identifier template(String name) {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, "block/" + name);
    }

    public static void registerTemplates(ModelEvent.RegisterStandalone event) {
        event.register(GEOMETRY, new UnbakedStandaloneModel<>() {
            @Override
            public void resolveDependencies(Resolver resolver) {
                TEMPLATES.forEach(resolver::markDependency);
            }

            @Override
            public StageGeometry bake(ModelBaker baker, ModelDebugName name) {
                return new StageGeometry(baker, TEMPLATES.stream().map(baker::getModel).toList());
            }
        });
    }

    public static void install(ModelEvent.ModifyBakingResult event) {
        var result = event.getBakingResult();
        var geometry = result.standaloneModels().get(GEOMETRY);
        if (geometry != null) {
            var crop = IUItem.crop.getBlock();
            var builtins = Set.of(BlockCropEntity.crop.getMultiModels(BlockCropEntity.crop));

            result.blockStateModels().computeIfPresent(crop.defaultBlockState(),
                    (state, sticks) -> new CropStageModel(sticks, geometry, builtins));
        }
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                             List<BlockStateModelPart> parts) {
        super.collectParts(level, pos, state, random, parts);
        String stage = level.getModelData(pos).get(TileEntityCrop.VISUAL_STAGE);
        if (stage != null && !builtinStates.contains(stage)) {
            geometry.get(stage).ifPresent(parts::add);
        }
    }

    private static final class StageGeometry {

        private final ModelBaker baker;
        private final List<ResolvedModel> templates;
        private volatile StageCache cache = new StageCache(Map.of());

        private StageGeometry(ModelBaker baker, List<ResolvedModel> templates) {
            this.baker = baker;
            this.templates = templates;
        }

        private Optional<BlockStateModelPart> get(String stage) {
            StageCache current = cache;
            if (current.stages != CropRegistryData.stageVisuals()) {
                current = refreshCache();
            }
            StageVisual visual = current.stages.get(stage);
            return visual == null ? Optional.empty() : current.models.computeIfAbsent(visual, this::bake);
        }

        private synchronized StageCache refreshCache() {
            var stages = CropRegistryData.stageVisuals();
            if (cache.stages != stages) {
                cache = new StageCache(stages);
            }
            return cache;
        }

        private Optional<BlockStateModelPart> bake(StageVisual stage) {
            ResolvedModel template = templates.get(stage.model());
            var base = cropMaterial(stage.texture(), template);
            var top = stage.topTexture() == null ? Optional.<Material>empty() : cropMaterial(stage.topTexture(), template);
            if (base.isEmpty() || (stage.topTexture() != null && top.isEmpty())) {
                return Optional.empty();
            }

            var overrides = new TextureSlots.Data.Builder().addTexture("texture", base.orElseThrow());
            top.ifPresent(material -> overrides.addTexture("texture1", material));
            var resolver = new TextureSlots.Resolver().addLast(overrides.build());
            for (ResolvedModel model = template; model != null; model = model.parent()) {
                resolver.addLast(model.wrapped().textureSlots());
            }
            var slots = resolver.resolve(template);
            var quads = template.bakeTopGeometry(slots, baker, Variant.SimpleModelState.DEFAULT.asModelState());
            return Optional.of(new SimpleModelWrapper(
                    quads, template.getTopAmbientOcclusion(), template.resolveParticleMaterial(slots, baker)));
        }

        private Optional<Material> cropMaterial(Identifier id, ResolvedModel template) {
            Material exact = new Material(id);
            if (hasBlockSprite(exact, template)) return Optional.of(exact);
            if (!Constants.MOD_ID.equals(id.getNamespace())) return Optional.empty();
            String path = id.getPath();
            String modern = "block/crop/";
            String legacy = "blocks/crop/";
            if (path.startsWith(legacy)) {
                path = modern + path.substring(legacy.length());
                Material normalized = new Material(id.withPath(path));
                if (hasBlockSprite(normalized, template)) return Optional.of(normalized);
            } else if (!path.startsWith(modern)) {
                return Optional.empty();
            }
            String name = path.substring(modern.length());
            return LEGACY_CROP_TEXTURES.keySet().stream()
                    .filter(name::startsWith)
                    .max(java.util.Comparator.comparingInt(String::length))
                    .map(prefix -> new Material(id.withPath(modern + LEGACY_CROP_TEXTURES.get(prefix)
                            + name.substring(prefix.length()))))
                    .filter(alias -> hasBlockSprite(alias, template));
        }

        private boolean hasBlockSprite(Material material, ResolvedModel template) {
            var sprite = baker.materials().get(material, template).sprite();
            return sprite.atlasLocation().equals(TextureAtlas.LOCATION_BLOCKS)
                    && !sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation());
        }
    }

    private static final class StageCache {
        private final Map<String, StageVisual> stages;
        private final Map<StageVisual, Optional<BlockStateModelPart>> models = new ConcurrentHashMap<>();

        private StageCache(Map<String, StageVisual> stages) {
            this.stages = stages;
        }
    }
}
