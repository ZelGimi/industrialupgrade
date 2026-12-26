package com.denfop.render;

import com.denfop.Constants;
import com.denfop.client.fluid.FluidAppearance;
import com.denfop.items.crop.ItemCrops;
import com.denfop.items.storage.ItemPattern;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class ItemPreviewModel implements ItemModel {
    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "item_preview");
    private static final ThreadLocal<Boolean> RESOLVING_PREVIEW = new ThreadLocal<>();
    private static final Vector3fc[] BOUNDS = {new Vector3f(), new Vector3f(1F, 1F, 1F)};

    private final ItemModel fallback;
    private final ModelRenderProperties properties;
    private final Matrix4fc transformation;

    private ItemPreviewModel(
            ItemModel fallback, ModelRenderProperties properties, Matrix4fc transformation) {
        this.fallback = fallback;
        this.properties = properties;
        this.transformation = transformation;
    }

    @Override
    public void update(
            ItemStackRenderState output,
            ItemStack item,
            ItemModelResolver resolver,
            ItemDisplayContext displayContext,
            @Nullable ClientLevel level,
            @Nullable ItemOwner owner,
            int seed) {
        if (Boolean.TRUE.equals(RESOLVING_PREVIEW.get())) {
            fallback.update(output, item, resolver, displayContext, level, owner, seed);
            return;
        }
        Preview preview = extractPreview(item, resolver, displayContext, level, owner, seed);
        if (preview == null) {
            fallback.update(output, item, resolver, displayContext, level, owner, seed);
            return;
        }
        output.appendModelIdentityElement(this);
        output.appendModelIdentityElement(preview.contentHash());
        output.appendModelIdentityElement(preview.label());
        if (preview.fluid() != null) {
            output.appendModelIdentityElement(preview.fluid());
            output.appendModelIdentityElement(preview.tint());
        }
        output.setAnimated();
        var layer = output.newLayer();
        properties.applyToLayer(layer, displayContext);
        layer.setUsesBlockLight(false);
        layer.setLocalTransform(transformation);
        layer.setExtents(() -> BOUNDS);
        layer.setupSpecialModel(PreviewRenderer.INSTANCE, preview);
    }

    private static @Nullable Preview extractPreview(
            ItemStack item,
            ItemModelResolver resolver,
            ItemDisplayContext displayContext,
            @Nullable ClientLevel level,
            @Nullable ItemOwner owner,
            int seed) {
        ItemStack previewStack = ItemStack.EMPTY;
        FluidStack fluid = FluidStack.EMPTY;
        boolean cropPreview = item.getItem() instanceof ItemCrops<?>;
        if (item.getItem() instanceof ItemCrops<?> crops) {
            var crop = crops.getCrop(0, item);
            if (crop != null && !crop.getDrops().isEmpty()) {
                previewStack = crop.getDrops().getFirst();
            }
        } else if (level != null && item.getItem() instanceof ItemPattern pattern) {
            ItemStack candidate = pattern.getPreviewStack(item, level.registryAccess());
            if (!candidate.isEmpty() && !(candidate.getItem() instanceof ItemPattern)) {
                previewStack = candidate;
            } else {
                fluid = pattern.getPreviewFluid(item, level.registryAccess());
            }
        }
        if (previewStack.isEmpty() && fluid.isEmpty()) {
            return null;
        }

        ItemStackRenderState nested = new ItemStackRenderState();
        if (!previewStack.isEmpty()) {
            RESOLVING_PREVIEW.set(true);
            try {
                resolver.updateForTopItem(
                        nested, previewStack, ItemDisplayContext.GUI, level, owner, seed);
            } finally {
                RESOLVING_PREVIEW.remove();
            }
        }

        String label = "";
        if (displayContext != ItemDisplayContext.GROUND) {
            if (!fluid.isEmpty()) {
                label = fluid.getAmount() + "mb";
            } else if (previewStack.getCount() > 1) {
                label = Integer.toString(previewStack.getCount());
            }
        }

        TextureAtlasSprite sprite = null;
        int tint = -1;
        if (!fluid.isEmpty()) {
            FluidAppearance appearance = FluidAppearance.of(fluid.getFluid());
            sprite = appearance.model().stillMaterial().sprite();
            tint = appearance.tint(fluid);
        }

        return new Preview(
                nested,
                cropPreview,
                sprite,
                tint,
                label,
                ItemStack.hashItemAndComponents(previewStack));
    }

    private record Preview(
            ItemStackRenderState item,
            boolean fullBright,
            @Nullable TextureAtlasSprite fluid,
            int tint,
            String label,
            int contentHash) {}

    private enum PreviewRenderer implements SpecialModelRenderer<Preview> {
        INSTANCE;

        @Override
        public void submit(
                @Nullable Preview preview,
                PoseStack pose,
                SubmitNodeCollector collector,
                int light,
                int overlay,
                boolean foil,
                int outlineColor) {
            if (preview == null) {
                return;
            }
            int itemLight = preview.fullBright() ? LightCoordsUtil.FULL_BRIGHT : light;
            if (!preview.item().isEmpty()) {
                pose.pushPose();
                pose.translate(0.5F, 0.5F, 0);
                preview.item()
                        .submit(
                                pose,
                                collector,
                                itemLight,
                                OverlayTexture.NO_OVERLAY,
                                outlineColor);
                pose.popPose();
            }
            if (preview.fluid() != null) {
                collector.submitCustomGeometry(
                        pose,
                        RenderTypes.itemTranslucent(TextureAtlas.LOCATION_BLOCKS),
                        (placement, vertices) -> fluidQuad(preview, placement, vertices, light));
            }
            if (!preview.label().isEmpty()) {
                Font font = Minecraft.getInstance().font;
                int background =
                        (int) (Minecraft.getInstance().options.getBackgroundOpacity(0) * 255) << 24;
                float x =
                        -font.width(preview.label()) / 2F - (preview.fluid() != null ? 13.5F : 0F);
                var text = Component.literal(preview.label()).getVisualOrderText();
                pose.pushPose();
                pose.translate(0.9, 0.25, 1);
                pose.mulPose(Axis.XP.rotationDegrees(180));
                pose.scale(0.025F, 0.025F, 1);
                collector.submitText(
                        pose,
                        x,
                        0,
                        text,
                        false,
                        Font.DisplayMode.NORMAL,
                        light,
                        0x20FFFFFF,
                        background,
                        0);
                collector
                        .order(1)
                        .submitText(
                                pose, x, 0, text, false, Font.DisplayMode.NORMAL, light, -1, 0, 0);
                pose.popPose();
            }
        }

        private static void fluidQuad(
                Preview preview, PoseStack.Pose pose, VertexConsumer vertices, int light) {
            TextureAtlasSprite sprite = preview.fluid();
            if (sprite == null) {
                return;
            }
            vertex(vertices, pose, 0, 1, sprite.getU0(), sprite.getV0(), preview.tint(), light);
            vertex(vertices, pose, 0, 0, sprite.getU0(), sprite.getV1(), preview.tint(), light);
            vertex(vertices, pose, 1, 0, sprite.getU1(), sprite.getV1(), preview.tint(), light);
            vertex(vertices, pose, 1, 1, sprite.getU1(), sprite.getV0(), preview.tint(), light);
        }

        private static void vertex(
                VertexConsumer vertices,
                PoseStack.Pose pose,
                float x,
                float y,
                float u,
                float v,
                int tint,
                int light) {
            vertices.addVertex(pose.pose(), x, y, 0.01F)
                    .setColor(tint)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(pose, 0, 0, 1);
        }

        @Override
        public void getExtents(Consumer<Vector3fc> output) {
            for (var bound : BOUNDS) {
                output.accept(bound);
            }
        }

        @Override
        public @Nullable Preview extractArgument(ItemStack stack) {
            Minecraft client = Minecraft.getInstance();
            return extractPreview(
                    stack,
                    client.getItemModelResolver(),
                    ItemDisplayContext.GUI,
                    client.level,
                    null,
                    0);
        }
    }

    public record Unbaked(Identifier base) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> CODEC =
                Identifier.CODEC.fieldOf("base").xmap(Unbaked::new, Unbaked::base);

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            resolver.markDependency(base);
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
            var baker = context.blockModelBaker();
            var model = baker.getModel(base);
            var properties =
                    ModelRenderProperties.fromResolvedModel(
                            baker, model, model.getTopTextureSlots());
            var fallback =
                    new CuboidItemModelWrapper.Unbaked(base, Optional.empty(), List.of())
                            .bake(context, transformation);
            return new ItemPreviewModel(fallback, properties, transformation);
        }
    }
}
