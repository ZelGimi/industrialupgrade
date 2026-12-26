package com.denfop.render.crop;

import com.denfop.IUCore;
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
import net.minecraftforge.client.event.ModelEvent;

import java.io.Reader;
import java.util.*;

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
        return new ResourceLocation(value);
    }

    private static ResourceLocation templateId(int model) {
        return id("industrialupgrade:models/block/crop_" + model + ".json");
    }

    public static void modifyBakingResult(ModelEvent.BakingCompleted event) {
        event.getModels().replaceAll((key, modelValue) ->
                key instanceof ModelResourceLocation model && model.getNamespace().equals(CROP_BLOCK.getNamespace())
                && model.getPath().equals(CROP_BLOCK.getPath()) && !"inventory".equals(model.getVariant())
                ? new CropBakedModel(modelValue) : modelValue);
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
        if (!missing.isEmpty())
            IUCore.LOGGER.warn("Crop sprites missing from block atlas: {}", missing);
    }

    private static List<BakedQuad> bakeVisual(FaceBakery bakery, CropRegistryData.Visual visual,
            Set<ResourceLocation> missing) {
        int model = visual.model();
        if (model < 0 || model >= templates.size())
            return List.of();

        if (PERFORMANCE && model == 0)
            model = 1;
        List<BakedQuad> quads = new ArrayList<>();
        TextureAtlasSprite base = atlas.getSprite(visual.texture());
        TextureAtlasSprite top = visual.topTexture() == null ? null : atlas.getSprite(visual.topTexture());
        TextureAtlasSprite missingSprite = atlas.getSprite(MissingTextureAtlasSprite.getLocation());
        if (base == missingSprite)
            missing.add(visual.texture());
        if (top == missingSprite)
            missing.add(visual.topTexture());
        for (BlockElement element : templates.get(model)) {
            for (var entry : element.faces.entrySet()) {
                BlockElementFace face = entry.getValue();
                TextureAtlasSprite sprite = "#texture1".equals(face.texture) ? top : base;
                if (sprite == null)
                    continue;

                quads.add(bakery.bakeQuad(element.from, element.to, face, sprite, entry.getKey(), BlockModelRotation.X0_Y0,
                        element.rotation, false, templateId(model)));
            }
        }
        return List.copyOf(quads);
    }

    public static void stitch(net.minecraftforge.client.event.TextureStitchEvent.Pre event) {
        if (!TextureAtlas.LOCATION_BLOCKS.equals(event.getAtlas().location()))
            return;
        for (CropRegistryData.Visual visual : CropRegistryData.visualSnapshot().values()) {
            event.addSprite(visual.texture());
            if (visual.topTexture() != null)
                event.addSprite(visual.topTexture());
        }

        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        for (String folder : List.of("textures/blocks/crop", "textures/block/crop")) {
            for (ResourceLocation file : resources.listResources(folder, p -> p.getPath().endsWith(".png")).keySet()) {
                String path = file.getPath();
                event.addSprite(new ResourceLocation(file.getNamespace(), path.substring(9, path.length() - 4)));
            }
        }
    }
}
