package com.denfop.render.blastfurnace;

import com.denfop.blockentity.mechanism.blastfurnace.block.BlockEntityBlastFurnaceMain;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class BlastFurnaceRenderer
        implements BlockEntityRenderer<BlockEntityBlastFurnaceMain, BlastFurnaceRenderer.State> {
    private static final double CASING_MARGIN = 0.04D;
    private final BlockModelResolver blockModels;

    public BlastFurnaceRenderer(BlockEntityRendererProvider.Context context) {
        this.blockModels = context.blockModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntityBlastFurnaceMain tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breaking);
        state.model.clear();
        Direction facing = tile.getFacing();
        if (tile.isFull() && facing.getAxis().isHorizontal()) {
            state.origin = casingOrigin(BlockPos.ZERO, facing);
            this.blockModels.update(
                    state.model, tile.getAssembledModelState(), BlockDisplayContext.create());
        }
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.model.isEmpty()) {
            return;
        }
        pose.pushPose();
        try {
            pose.translate(
                    state.origin.getX() - CASING_MARGIN,
                    state.origin.getY() - CASING_MARGIN,
                    state.origin.getZ() - CASING_MARGIN);
            float size = (float) (3 + 2 * CASING_MARGIN);
            pose.scale(size, size, size);
            state.model.submitMultiLayer(
                    pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        } finally {
            pose.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityBlastFurnaceMain tile) {
        BlockPos pos = tile.getBlockPos();
        if (!tile.isFull() || !tile.getFacing().getAxis().isHorizontal()) {
            return new AABB(pos);
        }
        BlockPos origin = casingOrigin(pos, tile.getFacing());
        return AABB.encapsulatingFullBlocks(origin, origin.offset(2, 2, 2)).inflate(CASING_MARGIN);
    }

    private static BlockPos casingOrigin(BlockPos controller, Direction facing) {
        return controller.relative(facing.getOpposite()).offset(-1, -1, -1);
    }

    public static final class State extends BlockEntityRenderState {
        private final BlockModelRenderState model = new BlockModelRenderState();
        private BlockPos origin = BlockPos.ZERO;
    }
}
