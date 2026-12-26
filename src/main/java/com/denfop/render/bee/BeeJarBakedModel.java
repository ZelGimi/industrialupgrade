package com.denfop.render.bee;

import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.api.bee.BeeRegistryData;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.geometry.UnbakedGeometryHelper;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BeeJarBakedModel extends BakedModelWrapper<BakedModel> {
    private static final ResourceLocation JAR = new ResourceLocation(Constants.MOD_ID, "jar_bee/bees");

    private final Map<ResourceLocation, List<BakedModel>> models = new HashMap<>();
    private Map<Integer, ResourceLocation> definitions = Map.of();
    private TextureAtlas atlas;

    private BeeJarBakedModel(BakedModel base) {
        super(base);
    }

    @SubscribeEvent
    public static void modifyBakingResult(ModelEvent.BakingCompleted event) {
        boolean found = false;
        for (var entry : event.getModels().entrySet()) {
            if (entry.getKey() instanceof net.minecraft.client.resources.model.ModelResourceLocation key && JAR.getNamespace()
                    .equals(key.getNamespace()) && JAR.getPath().equals(key.getPath()) && "inventory".equals(key.getVariant())) {
                entry.setValue(new BeeJarBakedModel(entry.getValue()));
                found = true;
            }
        }
        if (!found)
            IUCore.LOGGER.warn("[IU/BeeRender] No inventory model found for {}", JAR);
    }

    @SubscribeEvent
    public static void stitch(net.minecraftforge.client.event.TextureStitchEvent.Pre event) {
        if (!event.getAtlas().location().equals(TextureAtlas.LOCATION_BLOCKS))
            return;
        for (String folder : List.of("textures/item", "textures/items"))
            Minecraft.getInstance().getResourceManager().listResources(folder, id -> id.getPath().endsWith(".png")).keySet()
                    .forEach(id -> {
                String path = id.getPath();
                event.addSprite(new ResourceLocation(id.getNamespace(), path.substring(9, path.length() - 4)));
            });
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }

    @Override
    public BakedModel applyTransform(ItemTransforms.TransformType context, PoseStack pose, boolean leftHand) {
        originalModel.applyTransform(context, pose, leftHand);

        return this;
    }

    @Override
    public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
        Map<Integer, ResourceLocation> snapshot = BeeRegistryData.itemTextureSnapshot();
        TextureAtlas currentAtlas = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);
        if (snapshot != definitions || currentAtlas != atlas) {
            models.clear();
            definitions = snapshot;
            atlas = currentAtlas;
        }
        ResourceLocation texture = snapshot.get(stack.hasTag() ? stack.getTag().getInt("bee_id") : 0);

        if (texture == null || atlas == null)
            return List.of(originalModel);
        return models.computeIfAbsent(texture, this::bake);
    }

    private List<BakedModel> bake(ResourceLocation texture) {
        TextureAtlasSprite sprite = atlas.getSprite(texture);
        if (sprite == atlas.getSprite(MissingTextureAtlasSprite.getLocation())) {
            IUCore.LOGGER.warn("[IU/BeeRender] Missing item sprite {} in block atlas", texture);
        }

        List<BakedQuad> quads = UnbakedGeometryHelper.bakeElements(
                UnbakedGeometryHelper.createUnbakedItemElements(0, sprite),
                material -> sprite, BlockModelRotation.X0_Y0, JAR);
        Map<Direction, List<BakedQuad>> culled = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.values())
            culled.put(direction, List.of());
        BakedModel model = new SimpleBakedModel(List.copyOf(quads), culled,
                originalModel.useAmbientOcclusion(), originalModel.usesBlockLight(),
                originalModel.isGui3d(), sprite, originalModel.getTransforms(), ItemOverrides.EMPTY);
        return List.of(model);
    }
}
