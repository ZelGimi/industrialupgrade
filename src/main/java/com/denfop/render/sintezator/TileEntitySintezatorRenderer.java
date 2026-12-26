package com.denfop.render.sintezator;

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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;

import com.denfop.blockentity.base.BlockEntitySintezator;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class TileEntitySintezatorRenderer
        implements BlockEntityRenderer<BlockEntitySintezator, TileEntitySintezatorRenderer.State> {

    public TileEntitySintezatorRenderer(BlockEntityRendererProvider.Context context) {}

    private void prepareRenderState(
            BlockEntitySintezator tile,
            float partialTicks,
            PoseStack poseStack,
            State bufferSource,
            int combinedLight,
            int combinedOverlay) {
        poseStack.pushPose();

        for (int i = 0; i < 9; i++) {
            ItemStack stack = tile.inputslot.get(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem) {
                Block block = blockItem.getBlock();
                BlockState state = block.defaultBlockState();

                poseStack.pushPose();
                poseStack.translate(0.25 + 0.189 * (i % 3), 0.3125, 0.25 + 0.189 * (i / 3));
                poseStack.scale(0.125f, 0.125f, 0.125f);

                bufferSource.block(state, poseStack, combinedLight, combinedOverlay);

                poseStack.popPose();
            }
        }

        poseStack.popPose();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntitySintezator tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        state.blocks.clear();
        prepareRenderState(
                tile,
                partialTicks,
                new PoseStack(),
                state,
                state.lightCoords,
                OverlayTexture.NO_OVERLAY);
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (var block : state.blocks) {
            pose.pushPose();
            try {
                pose.mulPose(block.transform());
                block.model().submitMultiLayer(pose, collector, block.light(), block.overlay(), 0);
            } finally {
                pose.popPose();
            }
        }
    }

    public static final class State extends BlockEntityRenderState {
        private final List<BlockPlacement> blocks = new ArrayList<>();

        private void block(BlockState block, PoseStack pose, int light, int overlay) {
            var model = new BlockModelRenderState();
            Minecraft.getInstance()
                    .getBlockModelResolver()
                    .update(model, block, BlockDisplayContext.create());
            blockState(model, pose, light, overlay);
        }

        private void blockState(
                BlockModelRenderState model, PoseStack pose, int light, int overlay) {
            if (!model.isEmpty())
                blocks.add(
                        new BlockPlacement(
                                model, new Matrix4f(pose.last().pose()), light, overlay));
        }
    }

    private record BlockPlacement(
            BlockModelRenderState model, Matrix4f transform, int light, int overlay) {}
}
