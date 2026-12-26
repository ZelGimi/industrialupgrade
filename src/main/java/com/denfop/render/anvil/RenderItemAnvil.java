package com.denfop.render.anvil;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import java.util.IdentityHashMap;
import java.util.EnumMap;
import java.util.Map;

import com.denfop.IUItem;
import com.denfop.blockentity.base.BlockEntityAnvil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import static net.minecraft.world.item.ItemDisplayContext.FIXED;
import static net.minecraft.world.item.ItemDisplayContext.GROUND;

public class RenderItemAnvil
        implements BlockEntityRenderer<BlockEntityAnvil, RenderItemAnvil.State> {

    private ItemStack stack;
    private float rotation;
    private float prevRotation;

    public RenderItemAnvil(BlockEntityRendererProvider.Context p_173636_) {}

    private int transformModelCount(PoseStack poseStack, float partialTicks) {

        int modelCount = 1;
        float offsetY = 1.0F;

        poseStack.translate(0.5, 0.25F * offsetY + 0.25, 0.5);

        poseStack.scale(0.4F, 0.4F, 0.4F);

        rotation = (prevRotation + (rotation - prevRotation) * (partialTicks)) % 360;

        prevRotation = rotation;
        rotation += 2F;

        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));

        return modelCount;
    }

    public void renderItem(
            ItemStack itemStack,
            Level level,
            PoseStack poseStack,
            State buffer,
            int light,
            int overlay,
            float partialTicks) {
        if (itemStack.isEmpty()) {
            return;
        }

        var bakedModel = buffer.resolveItem(itemStack, FIXED, level, 0);
        RandomSource random = level.getRandom();
        if (!bakedModel.isEmpty()) {
            boolean isGui3d = bakedModel.usesBlockLight();

            poseStack.pushPose();
            poseStack.translate(0, 2, 0);

            int count = transformModelCount(poseStack, partialTicks);

            for (int i = 0; i < 1; ++i) {
                poseStack.pushPose();

                if (isGui3d) {
                    if (i > 0) {
                        float xOffset = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                        float yOffset = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                        float zOffset = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                        poseStack.translate(xOffset, yOffset, zOffset);
                    }
                } else {
                    if (i > 0) {
                        float xOffset = (random.nextFloat() * 2.0F - 1.0F) * 0.075F;
                        float yOffset = (random.nextFloat() * 2.0F - 1.0F) * 0.075F;
                        poseStack.translate(xOffset, yOffset, 0.0F);
                    }
                }

                buffer.itemState(bakedModel, poseStack, light, overlay);
                poseStack.popPose();
            }

            poseStack.popPose();
        }
    }

    private void prepareRenderState(
            BlockEntityAnvil tile,
            float partialTicks,
            PoseStack poseStack,
            State buffer,
            int combinedLight,
            int combinedOverlay) {
        poseStack.pushPose();
        if (!tile.active.isEmpty()) {
            if (this.stack == null) {
                this.stack = new ItemStack(IUItem.iuingot.getStack(10));
            }
            renderItem(
                    stack,
                    tile.getLevel(),
                    poseStack,
                    buffer,
                    combinedLight,
                    combinedOverlay,
                    partialTicks);
        }
        poseStack.popPose();
        ItemStack itemStack = tile.inputSlotA.get(0);
        if (!itemStack.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5, 1, 0.3);

            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            buffer.item(
                    itemStack,
                    GROUND,
                    combinedLight,
                    combinedOverlay,
                    poseStack,
                    tile.getLevel(),
                    0);
            if (tile.facing == 5 || tile.facing == 4) {
                poseStack.translate(0, -1, -0.05);

            } else {
                poseStack.translate(-1, 0, -0.05);
            }
            for (int i = 0; i < itemStack.getCount() - 1; i++) {
                poseStack.translate(0, 0, -0.0075);
                buffer.item(
                        itemStack,
                        GROUND,
                        combinedLight,
                        combinedOverlay,
                        poseStack,
                        tile.getLevel(),
                        0);
            }
            poseStack.popPose();
        }

        ItemStack outputStack = tile.outputSlot.get(0);
        if (!outputStack.isEmpty()) {
            poseStack.pushPose();

            poseStack.translate(1.3, 1.0, 0.4);
            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            if (tile.facing == 5 || tile.facing == 4) {
                poseStack.translate(-0.75, 1, 0.0);

            } else {
                poseStack.translate(0, 0, 0.0);
            }

            for (int i = 0; i < outputStack.getCount(); i++) {
                poseStack.translate(0, 0, -0.0075);
                buffer.item(
                        outputStack,
                        GROUND,
                        combinedLight,
                        combinedOverlay,
                        poseStack,
                        tile.getLevel(),
                        0);
            }

            poseStack.popPose();
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntityAnvil tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        state.items.clear();
        state.itemModels.clear();
        try {
            prepareRenderState(
                    tile,
                    partialTicks,
                    new PoseStack(),
                    state,
                    state.lightCoords,
                    OverlayTexture.NO_OVERLAY);
        } finally {
            state.itemModels.clear();
        }
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (var item : state.items) {
            pose.pushPose();
            try {
                pose.mulPose(item.transform());
                item.model().submit(pose, collector, item.light(), item.overlay(), 0);
            } finally {
                pose.popPose();
            }
        }
    }

    public static final class State extends BlockEntityRenderState {
        private final List<ItemPlacement> items = new ArrayList<>();
        private final Map<ItemStack, EnumMap<ItemDisplayContext, ItemStackRenderState>> itemModels =
                new IdentityHashMap<>();

        private ItemStackRenderState resolveItem(
                ItemStack stack, ItemDisplayContext context, Level level, int seed) {
            if (seed != 0) return resolve(stack, context, level, seed);
            return itemModels
                    .computeIfAbsent(stack, ignored -> new EnumMap<>(ItemDisplayContext.class))
                    .computeIfAbsent(context, ignored -> resolve(stack, context, level, seed));
        }

        private static ItemStackRenderState resolve(
                ItemStack stack, ItemDisplayContext context, Level level, int seed) {
            var model = new ItemStackRenderState();
            Minecraft.getInstance()
                    .getItemModelResolver()
                    .updateForTopItem(model, stack, context, level, null, seed);
            return model;
        }

        private void item(
                ItemStack stack,
                ItemDisplayContext context,
                int light,
                int overlay,
                PoseStack pose,
                Level level,
                int seed) {
            if (!stack.isEmpty())
                itemState(resolveItem(stack, context, level, seed), pose, light, overlay);
        }

        private void itemState(ItemStackRenderState model, PoseStack pose, int light, int overlay) {
            if (!model.isEmpty())
                items.add(
                        new ItemPlacement(model, new Matrix4f(pose.last().pose()), light, overlay));
        }
    }

    private record ItemPlacement(
            ItemStackRenderState model, Matrix4f transform, int light, int overlay) {}
}
