package com.denfop.render.advoilrefiner;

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

import com.denfop.blockentity.mechanism.BlockEntityAdvOilRefiner;
import com.denfop.render.RenderFluidBlock;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class TileEntityAdvOilRefinerRender implements BlockEntityRenderer<BlockEntityAdvOilRefiner, TileEntityAdvOilRefinerRender.State> {

    private final BlockEntityRendererProvider.Context contex;
    private float rotation = 0;
    private float prevRotation = 0;

    public TileEntityAdvOilRefinerRender(BlockEntityRendererProvider.Context context) {
        this.contex = context;
    }

    private void prepareRenderState(BlockEntityAdvOilRefiner tile, float partialTicks, PoseStack poseStack, State bufferSource,
                       int packedLight, int packedOverlay) {
        if (!tile.getFluidTank(0).getFluid().isEmpty()) {
            poseStack.pushPose();
            float dopY = 0;
            if (tile.facing == 2) {
                poseStack.translate(0.437 + 0.425, 0.25 + dopY, 0.0125 + 0.4175);
            }
            if (tile.facing == 3) {
                poseStack.translate(0.437 + 0.45, 0.25 + dopY, +0.8825 + 0.435);
            }
            if (tile.facing == 4) {
                poseStack.translate(0.0125 + 0.4175, 0.25 + dopY, +0.437 + 0.425);
            }
            if (tile.facing == 5) {
                poseStack.translate(0.8825 + 0.435, 0.25 + dopY, +0.437 + 0.45);
            }
            final float scale = tile.getFluidTank(0).getFluidAmount() * 1F / tile.getFluidTank(0).getCapacity();
            bufferSource.fluids.add(RenderFluidBlock.extractFluid(tile.getFluidTank(0).getFluid(), tile.getLevel(), tile.getPos(), poseStack, scale * 0.88f, 0.125f));
            poseStack.popPose();
        }
        if (!tile.getFluidTank(1).getFluid().isEmpty()) {
            poseStack.pushPose();
            float dopY = 0;
            if (tile.facing == 2) {
                poseStack.translate(0.8225 + 0.43, 0.25 + dopY, 0.25 + 0.4375);
            }
            if (tile.facing == 3) {
                poseStack.translate(0.8225 + 0.435, 0.254 + dopY, 0.626 + 0.435);
            }
            if (tile.facing == 4) {
                poseStack.translate(0.25 + 0.4375, 0.25 + dopY, 0.8225 + 0.43);
            }
            if (tile.facing == 5) {
                poseStack.translate(0.626 + 0.435, 0.25 + dopY, 0.8225 + 0.435);
            }
            final float scale = tile.getFluidTank(1).getFluidAmount() * 1F / tile.getFluidTank(1).getCapacity();
            bufferSource.fluids.add(RenderFluidBlock.extractFluid(tile.getFluidTank(1).getFluid(), tile.getLevel(), tile.getPos(), poseStack, scale * 0.88f, 0.125f, 1));
            poseStack.popPose();
        }
        if (!tile.getFluidTank(2).getFluid().isEmpty()) {
            poseStack.pushPose();
            float dopY = 0;
            if (tile.facing == 2) {
                poseStack.translate(+0.0495 + 0.43, +0.25 + dopY, +0.25 + 0.4375);
            }
            if (tile.facing == 3) {
                poseStack.translate(+0.0495 + 0.435, +0.25 + dopY, +0.626 + 0.435);
            }
            if (tile.facing == 4) {
                poseStack.translate(+0.25 + 0.4375, +0.25 + dopY, +0.0495 + 0.43);
            }
            if (tile.facing == 5) {
                poseStack.translate(+0.626 + 0.435, +0.25 + dopY, +0.0495 + 0.435);
            }

            final float scale = tile.getFluidTank(2).getFluidAmount() * 1F / tile.getFluidTank(2).getCapacity();
            bufferSource.fluids.add(RenderFluidBlock.extractFluid(tile.getFluidTank(2).getFluid(), tile.getLevel(), tile.getPos(), poseStack, scale * 0.88f, 0.125f, 2));
            poseStack.popPose();
        }
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(BlockEntityAdvOilRefiner tile, State state, float partialTicks, Vec3 cameraPosition,
                                   @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.fluids.clear();
        prepareRenderState(tile, partialTicks, new PoseStack(), state, state.lightCoords, OverlayTexture.NO_OVERLAY);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (var fluid : state.fluids) if (fluid != null) fluid.submit(pose, collector);
    }

    public static final class State extends BlockEntityRenderState {
        private final List<RenderFluidBlock.FluidRenderState> fluids = new ArrayList<>();

        
    }

    
}
