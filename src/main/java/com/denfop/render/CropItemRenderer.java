package com.denfop.render;

import com.denfop.api.crop.ICrop;
import com.denfop.items.crop.ItemCrops;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

public class CropItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final CropItemRenderer INSTANCE = new CropItemRenderer(
            Minecraft.getInstance().getBlockEntityRenderDispatcher(),
            Minecraft.getInstance().getEntityModels()
    );

    public CropItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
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

        if (!(stack.getItem() instanceof ItemCrops<?> cropItem)) {
            return;
        }

        ItemStack renderStack = stack;

        if (Screen.hasShiftDown()) {
            ICrop crop = cropItem.getCrop(0, stack);

            if (crop != null && !crop.getDrops().isEmpty()) {
                ItemStack drop = crop.getDrops().get(0);

                if (!drop.isEmpty()) {
                    renderStack = drop.copy();
                }
            }
        }

        if (renderStack.isEmpty()) {
            return;
        }

        BakedModel model = itemRenderer.getModel(
                renderStack,
                mc.level,
                null,
                0
        );

        poseStack.pushPose();

        ByteBufferBuilder byteBufferBuilder = new ByteBufferBuilder(786432);
        MultiBufferSource.BufferSource itemBuffer =
                MultiBufferSource.immediate(byteBufferBuilder);

        try {
            Lighting.setupForFlatItems();

            poseStack.translate(0.5F, 0.5F, 0.0F);

            itemRenderer.render(
                    renderStack,
                    ItemDisplayContext.GUI,
                    false,
                    poseStack,
                    itemBuffer,
                    LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,
                    model
            );

            itemBuffer.endBatch();
        } finally {
            byteBufferBuilder.close();
            poseStack.popPose();

            restoreLighting(mc, displayContext);
        }

        if (Screen.hasShiftDown()
                && renderStack.getCount() > 1
                && displayContext != ItemDisplayContext.GROUND) {
            drawTextOverlay(
                    String.valueOf(renderStack.getCount()),
                    mc,
                    poseStack,
                    buffer,
                    packedLight
            );
        }
    }

    private void restoreLighting(Minecraft mc,
            ItemDisplayContext displayContext) {
        switch (displayContext) {
            case GUI, FIXED -> Lighting.setupForFlatItems();

            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND ->
                    Lighting.setupForEntityInInventory();

            case GROUND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> {
                if (mc.level != null
                        && mc.level.dimension() == Level.NETHER) {
                    Lighting.setupNetherLevel();
                } else {
                    Lighting.setupLevel();
                }
            }

            default -> Lighting.setupLevel();
        }
    }

    private void drawTextOverlay(String text,
            Minecraft mc,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight) {
        Font font = mc.font;

        poseStack.pushPose();

        try {
            poseStack.translate(0.9D, 0.25D, 1.0D);
            poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
            poseStack.scale(0.025F, 0.025F, 1.0F);

            Matrix4f matrix = poseStack.last().pose();

            float bgOpacity = mc.options.getBackgroundOpacity(0.0F);
            int bgColor = (int)(bgOpacity * 255.0F) << 24;

            float x = -font.width(text) / 2.0F;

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
}
