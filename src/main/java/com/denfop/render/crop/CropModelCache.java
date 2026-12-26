package com.denfop.render.crop;

import com.denfop.IUCore;
import com.denfop.Constants;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import com.denfop.api.crop.CropRegistryData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.io.Reader;
import java.util.*;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class CropModelCache {
    private static final ResourceLocation CROP_BLOCK = id("industrialupgrade:crop/crop");
    private static final boolean PERFORMANCE = "performance".equalsIgnoreCase(
            System.getProperty("industrialupgrade.crop.profile", "quality"));

    private static volatile Map<String, List<BakedQuad>> stages = Map.of();
    private static List<List<BlockElement>> templates = List.of();
    private static TextureAtlas atlas;
    private static Map<String, CropRegistryData.Visual> bakedDefinitions;
    private static boolean rebuildPending;
    private static Level dirtyLevel;
    private static final Set<SectionPos> dirtySections = new HashSet<>();

    private CropModelCache() {}

    private static ResourceLocation id(String value) {
        return ResourceLocation.parse(value);
    }

    private static ResourceLocation templateId(int model) {
        return id("industrialupgrade:models/block/crop_" + model + ".json");
    }

    @SubscribeEvent
    public static void modifyBakingResult(ModelEvent.ModifyBakingResult event) {
        int wrapped = 0;
        for (var entry : event.getModels().entrySet()) {
            var key = entry.getKey();
            if (key.id().equals(CROP_BLOCK) && !"inventory".equals(key.getVariant())) {
                if (!(entry.getValue() instanceof CropBakedModel)) {
                    entry.setValue(new CropBakedModel(entry.getValue()));
                }
                wrapped++;
            }
        }
        if (wrapped == 0)
            IUCore.LOGGER.warn("[IU/CropRender] No block models found for {}", CROP_BLOCK);
        else
            IUCore.LOGGER.info("[IU/CropRender] Wrapped {} crop block models", wrapped);
    }

    @SubscribeEvent
    public static void registerReloadListener(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) CropModelCache::reload);
    }

    public static void reload(ResourceManager resources) {
        List<List<BlockElement>> loaded = new ArrayList<>(3);
        for (int model = 0; model < 3; model++) {
            ResourceLocation path = templateId(model);
            try (Reader reader = resources.getResourceOrThrow(path).openAsReader()) {
                loaded.add(List.copyOf(BlockModel.fromStream(reader).getElements()));
            } catch (Exception failure) {
                IUCore.LOGGER.error("Could not load crop template {}", path, failure);

                loaded.add(List.of());
            }
        }
        templates = List.copyOf(loaded);
        atlas = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);
        bake(CropRegistryData.visualSnapshot());
        rebuildPending = true;
    }

    public static void markDirty(Level level, BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isSameThread()) {
            BlockPos copy = pos.immutable();
            mc.execute(() -> markDirty(level, copy));
            return;
        }
        if (mc.level != level)
            return;
        if (dirtyLevel != level) {
            dirtySections.clear();
            dirtyLevel = level;
        }
        dirtySections.add(SectionPos.of(pos));
    }

    public static void clientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (dirtyLevel != mc.level) {
            dirtySections.clear();
            dirtyLevel = mc.level;
        }
        if (mc.level == null || atlas == null || templates.size() != 3)
            return;
        Map<String, CropRegistryData.Visual> definitions = CropRegistryData.visualSnapshot();
        if (definitions != bakedDefinitions) {
            if (!definitions.equals(bakedDefinitions)) {
                bake(definitions);
                rebuildPending = true;
            } else {
                bakedDefinitions = definitions;
            }
        }
        if (rebuildPending) {
            rebuildPending = false;

            mc.levelRenderer.allChanged();
        } else {
            for (SectionPos section : dirtySections) {
                mc.levelRenderer.setSectionDirty(section.x(), section.y(), section.z());
            }
        }
        dirtySections.clear();
    }

    public static List<BakedQuad> quads(String stage) {
        return stage == null || stage.isEmpty() ? List.of() : stages.getOrDefault(stage, List.of());
    }

    private static void bake(Map<String, CropRegistryData.Visual> definitions) {
        Map<CropRegistryData.Visual, List<BakedQuad>> shared = new HashMap<>();
        Map<String, List<BakedQuad>> result = new HashMap<>();
        Set<ResourceLocation> missing = new HashSet<>();
        FaceBakery bakery = new FaceBakery();
        for (var entry : definitions.entrySet()) {
            CropRegistryData.Visual visual = entry.getValue();
            result.put(entry.getKey(), shared.computeIfAbsent(visual, key -> bakeVisual(bakery, key, missing)));
        }
        stages = Map.copyOf(result);
        bakedDefinitions = definitions;
        if (!definitions.isEmpty()) {
            long visible = result.values().stream().filter(quads -> !quads.isEmpty()).count();
            IUCore.LOGGER.info("[IU/CropRender] Baked {}/{} plant stages", visible, definitions.size());
        }
        if (!missing.isEmpty())
            IUCore.LOGGER.warn("Crop sprites missing from block atlas: {}", missing);
    }

    private static TextureAtlasSprite resolveCropSprite(ResourceLocation texture,
            TextureAtlasSprite missingSprite,
            Set<ResourceLocation> missing) {
        TextureAtlasSprite sprite = atlas.getSprite(texture);
        if (sprite != missingSprite)
            return sprite;

        if (Constants.MOD_ID.equals(texture.getNamespace())) {
            String path = texture.getPath();
            String cropPath = null;
            if (path.startsWith("blocks/crop/")) {
                cropPath = path.substring("blocks/crop/".length());
            } else if (path.startsWith("block/crop/")) {
                cropPath = path.substring("block/crop/".length());
            }
            if (cropPath != null) {
                String normalized = "block/crop/" + cropPath;
                sprite = atlas.getSprite(id(texture.getNamespace() + ":" + normalized));
                if (sprite != missingSprite)
                    return sprite;

                String alias = legacyCropName(cropPath);
                if (!alias.equals(cropPath)) {
                    sprite = atlas.getSprite(id(texture.getNamespace() + ":block/crop/" + alias));
                    if (sprite != missingSprite)
                        return sprite;
                }
            }
        }
        missing.add(texture);
        return missingSprite;
    }

    private static String legacyCropName(String name) {
        String[][] aliases = {
            {"beetroots_stage_", "beet_"},
                    {"carrots_stage_", "carrot_"},
                    {"nether_wart_stage_", "nether_wart_"},
                    {"potatoes_stage_", "potato_"},
                    {"stickreed_rubber_", "rubber_reed_"},
                    {"stickreed_", "reed_"},
                    {"wheat_stage_", "wheat_"}
        };
        for (String[] alias : aliases) {
            if (name.startsWith(alias[0])) {
                return alias[1] + name.substring(alias[0].length());
            }
        }
        return name;
    }

    private static List<BakedQuad> bakeVisual(FaceBakery bakery, CropRegistryData.Visual visual,
            Set<ResourceLocation> missing) {
        int model = visual.model();
        if (model < 0 || model >= templates.size())
            return List.of();

        if (PERFORMANCE && model == 0)
            model = 1;
        List<BakedQuad> quads = new ArrayList<>();
        TextureAtlasSprite missingSprite = atlas.getSprite(MissingTextureAtlasSprite.getLocation());
        TextureAtlasSprite base = resolveCropSprite(visual.texture(), missingSprite, missing);
        TextureAtlasSprite top = visual.topTexture() == null ? null
                : resolveCropSprite(visual.topTexture(), missingSprite, missing);
        for (BlockElement element : templates.get(model)) {
            for (var entry : element.faces.entrySet()) {
                BlockElementFace face = entry.getValue();
                TextureAtlasSprite sprite = "#texture1".equals(face.texture()) ? top : base;
                if (sprite == null)
                    continue;

                quads.add(bakery.bakeQuad(element.from, element.to, face, sprite, entry.getKey(), BlockModelRotation.X0_Y0,
                        element.rotation, false));
            }
        }
        return List.copyOf(quads);
    }
}
