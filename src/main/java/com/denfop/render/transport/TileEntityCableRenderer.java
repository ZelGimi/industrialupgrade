package com.denfop.render.transport;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;

import com.denfop.blockentity.transport.tiles.BlockEntityMultiCable;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

public class TileEntityCableRenderer
        implements BlockEntityRenderer<BlockEntityMultiCable, TileEntityCableRenderer.State> {

    private static final float FACADE_THICKNESS = 1.0F / 16.0F;
    private static final float SURFACE_EPSILON = 0.001F;
    private static final float EDGE_INSET = 0.001F;

    public TileEntityCableRenderer(BlockEntityRendererProvider.Context context) {}

    private void prepareRenderState(
            BlockEntityMultiCable te,
            float partialTicks,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int packedOverlay) {

        if (te == null || te.getLevel() == null || !te.hasAnyFacade()) {
            return;
        }

        poseStack.pushPose();

        for (Direction side : Direction.values()) {
            ItemStack facadeStack = te.getFacade(side);
            if (facadeStack.isEmpty()) {
                continue;
            }

            if (!(facadeStack.getItem() instanceof BlockItem blockItem)) {
                continue;
            }

            BlockState facadeState = blockItem.getBlock().defaultBlockState();
            if (facadeState.getRenderShape() != RenderShape.MODEL) {
                continue;
            }

            this.renderFacadePlate(
                    side, facadeState, poseStack, bufferSource, packedLight, packedOverlay);
        }

        poseStack.popPose();
    }

    private void renderFacadePlate(
            Direction side,
            BlockState facadeState,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int packedOverlay) {
        poseStack.pushPose();
        this.applyPlateTransform(poseStack, side);

        bufferSource.block(facadeState, poseStack, packedLight, packedOverlay);

        poseStack.popPose();
    }

    private void applyPlateTransform(PoseStack poseStack, Direction side) {
        float min = EDGE_INSET;
        float max = 1.0F - EDGE_INSET;
        float planar = max - min;

        switch (side) {
            case NORTH -> {
                poseStack.translate(min, min, -SURFACE_EPSILON);
                poseStack.scale(planar, planar, FACADE_THICKNESS);
            }
            case SOUTH -> {
                poseStack.translate(min, min, 1.0F - FACADE_THICKNESS + SURFACE_EPSILON);
                poseStack.scale(planar, planar, FACADE_THICKNESS);
            }
            case WEST -> {
                poseStack.translate(-SURFACE_EPSILON, min, min);
                poseStack.scale(FACADE_THICKNESS, planar, planar);
            }
            case EAST -> {
                poseStack.translate(1.0F - FACADE_THICKNESS + SURFACE_EPSILON, min, min);
                poseStack.scale(FACADE_THICKNESS, planar, planar);
            }
            case DOWN -> {
                poseStack.translate(min, -SURFACE_EPSILON, min);
                poseStack.scale(planar, FACADE_THICKNESS, planar);
            }
            case UP -> {
                poseStack.translate(min, 1.0F - FACADE_THICKNESS + SURFACE_EPSILON, min);
                poseStack.scale(planar, FACADE_THICKNESS, planar);
            }
        }
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityMultiCable tile) {
        return new AABB(tile.getBlockPos()).inflate(SURFACE_EPSILON);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntityMultiCable tile,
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
