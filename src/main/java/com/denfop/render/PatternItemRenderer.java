package com.denfop.render;

import com.denfop.items.storage.ItemPattern;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import org.joml.Matrix4f;

public class PatternItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final PatternItemRenderer INSTANCE =
            new PatternItemRenderer(
            Minecraft.getInstance().getBlockEntityRenderDispatcher(),
            Minecraft.getInstance().getEntityModels()
    );

    public PatternItemRenderer(BlockEntityRenderDispatcher dispatcher,
            EntityModelSet modelSet) {
        super(dispatcher, modelSet);
    }

    @Override
    public void renderByItem(ItemStack stack,
            ItemDisplayContext displayContext,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();
        ItemRenderer itemRenderer = mc.getItemRenderer();

        if (!(stack.getItem() instanceof ItemPattern patternItem)) {
            return;
        }

        ItemStack renderStack = ItemStack.EMPTY;
        FluidStack renderFluid = FluidStack.EMPTY;

        if (Screen.hasShiftDown()) {
            ItemStack previewItem = patternItem.getPreviewStack(
                    stack,
                    mc.level.registryAccess()
            );

            if (!previewItem.isEmpty()
                    && !(previewItem.getItem() instanceof ItemPattern)) {
                renderStack = previewItem;
            } else {
                FluidStack previewFluid = patternItem.getPreviewFluid(
                        stack,
                        mc.level.registryAccess()
                );

                if (!previewFluid.isEmpty()) {
                    renderFluid = previewFluid.copy();
                }
            }
        }

        if (!renderStack.isEmpty()
                && renderStack.getItem() != stack.getItem()) {
            BakedModel model = itemRenderer.getModel(
                    renderStack,
                    mc.level,
                    null,
                    0
            );

            poseStack.pushPose();

            ByteBufferBuilder byteBufferBuilder =
                    new ByteBufferBuilder(786432);

            MultiBufferSource.BufferSource itemBuffer =
                    MultiBufferSource.immediate(
                    byteBufferBuilder
            );

            try {
                Lighting.setupForFlatItems();

                poseStack.translate(
                        0.5F,
                        0.5F,
                        0.0F
                );

                itemRenderer.render(
                        renderStack,
                        ItemDisplayContext.GUI,
                        false,
                        poseStack,
                        itemBuffer,
                        packedLight,
                        OverlayTexture.NO_OVERLAY,
                        model
                );

                itemBuffer.endBatch();
            } finally {
                Lighting.setupFor3DItems();

                byteBufferBuilder.close();

                poseStack.popPose();

                RenderSystem.setShaderColor(
                        1.0F,
                        1.0F,
                        1.0F,
                        1.0F
                );

                RenderSystem.disableBlend();
            }

            int count = renderStack.getCount();

            if (count > 1
                    && displayContext != ItemDisplayContext.GROUND) {
                drawTextOverlay(
                        String.valueOf(count),
                        mc,
                        poseStack,
                        buffer,
                        packedLight,
                        false
                );
            }

            return;
        }

        if (!renderFluid.isEmpty()) {
            poseStack.pushPose();

            try {
                poseStack.translate(
                        0.0F,
                        1.0F,
                        0.01F
                );

                poseStack.scale(
                        1.0F,
                        -1.0F,
                        1.0F
                );

                renderFluidInGui(
                        renderFluid,
                        poseStack,
                        buffer,
                        packedLight
                );
            } finally {
                poseStack.popPose();

                Lighting.setupFor3DItems();

                RenderSystem.setShaderColor(
                        1.0F,
                        1.0F,
                        1.0F,
                        1.0F
                );

                RenderSystem.disableBlend();
            }

            if (displayContext != ItemDisplayContext.GROUND) {
                drawTextOverlay(
                        renderFluid.getAmount() + "mb",
                        mc,
                        poseStack,
                        buffer,
                        packedLight,
                        true
                );
            }
        }
    }

    private void drawTextOverlay(String text,
            Minecraft mc,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            boolean fluid) {
        Font font = mc.font;

        poseStack.pushPose();

        try {
            poseStack.translate(
                    0.9D,
                    0.25D,
                    1.0D
            );

            poseStack.mulPose(
                    Axis.XP.rotationDegrees(180.0F)
            );

            poseStack.scale(
                    0.025F,
                    0.025F,
                    1.0F
            );

            Matrix4f matrix =
                    poseStack.last().pose();

            float bgOpacity =
                    mc.options.getBackgroundOpacity(0.0F);

            int bgColor =
                    (int)(bgOpacity * 255.0F) << 24;

            float x =
                    -font.width(text) / 2.0F;

            if (fluid) {
                x -= 13.5F;
            }

            font.drawInBatch(
                    text,
                    x,
                    0.0F,
                    553648127,
                    false,
                    matrix,
                    buffer,
                    Font.DisplayMode.NORMAL,
                    bgColor,
                    packedLight
            );

            font.drawInBatch(
                    text,
                    x,
                    0.0F,
                    -1,
                    false,
                    matrix,
                    buffer,
                    Font.DisplayMode.NORMAL,
                    0,
                    packedLight
            );
        } finally {
            poseStack.popPose();
        }
    }

    private void renderFluidInGui(FluidStack fluidStack,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight) {
        Minecraft mc = Minecraft.getInstance();

        IClientFluidTypeExtensions fluidExtensions =
                IClientFluidTypeExtensions.of(
                fluidStack.getFluid()
        );

        ResourceLocation stillTexture =
                fluidExtensions.getStillTexture(
                fluidStack
        );

        if (stillTexture == null) {
            return;
        }

        TextureAtlasSprite sprite =
                mc.getTextureAtlas(
                InventoryMenu.BLOCK_ATLAS
        ).apply(stillTexture);

        int tint =
                fluidExtensions.getTintColor(
                fluidStack
        );

        int a = (tint >> 24) & 0xFF;
        int r = (tint >> 16) & 0xFF;
        int g = (tint >> 8) & 0xFF;
        int b = tint & 0xFF;

        if (a == 0) {
            a = 255;
        }

        Matrix4f matrix =
                poseStack.last().pose();

        RenderSystem.enableBlend();

        RenderSystem.defaultBlendFunc();

        RenderSystem.setShader(
                GameRenderer::getPositionTexColorShader
        );

        RenderSystem.setShaderTexture(
                0,
                InventoryMenu.BLOCK_ATLAS
        );

        RenderSystem.setShaderColor(
                1.0F,
                1.0F,
                1.0F,
                1.0F
        );

        BufferBuilder bufferBuilder =
                Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_TEX_COLOR
        );

        addVertex(
                bufferBuilder,
                matrix,
                0,
                0,
                0,
                sprite.getU0(),
                sprite.getV0(),
                r,
                g,
                b,
                a
        );

        addVertex(
                bufferBuilder,
                matrix,
                0,
                16,
                0,
                sprite.getU0(),
                sprite.getV1(),
                r,
                g,
                b,
                a
        );

        addVertex(
                bufferBuilder,
                matrix,
                16,
                16,
                0,
                sprite.getU1(),
                sprite.getV1(),
                r,
                g,
                b,
                a
        );

        addVertex(
                bufferBuilder,
                matrix,
                16,
                0,
                0,
                sprite.getU1(),
                sprite.getV0(),
                r,
                g,
                b,
                a
        );

        BufferUploader.drawWithShader(
                bufferBuilder.buildOrThrow()
        );

        RenderSystem.disableBlend();

        RenderSystem.setShaderColor(
                1.0F,
                1.0F,
                1.0F,
                1.0F
        );
    }

    private void addVertex(VertexConsumer consumer,
            Matrix4f matrix,
            float x,
            float y,
            float z,
            float u,
            float v,
            int r,
            int g,
            int b,
            int a) {
        consumer.addVertex(
                matrix,
                x / 16.0F,
                y / 16.0F,
                z
        )
                .setUv(u, v)
                .setColor(
                r,
                g,
                b,
                a
        );
    }
}
