package com.denfop.render.autocollector;

import com.denfop.api.transfer.MachineFluidTank;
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

import com.denfop.blockentity.mechanism.BlockEntityAutoLatexCollector;
import com.denfop.render.RenderFluidBlock;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.neoforged.neoforge.fluids.FluidStack;


public class TileEntityRenderAutoLatexCollector implements BlockEntityRenderer<BlockEntityAutoLatexCollector, TileEntityRenderAutoLatexCollector.State> {
    private final BlockEntityRendererProvider.Context contex;

    public TileEntityRenderAutoLatexCollector(BlockEntityRendererProvider.Context p_173636_) {
        this.contex = p_173636_;
    }

    private void prepareRenderState(BlockEntityAutoLatexCollector te, float partialTicks, PoseStack poseStack,
                       State bufferSource, int packedLight, int combinedOverlay) {
        MachineFluidTank tank = te.tank;
        FluidStack fluidStack = tank.getFluid();
        if (!fluidStack.isEmpty()) {
            final float scale = (te.tank.getFluidAmount()) * 1F / te.tank.getCapacity();


            poseStack.pushPose();
            poseStack.translate(0.55, -0.38, 0.55);
            poseStack.translate(0.0, 0.4, 0.0);
            bufferSource.fluids.add(RenderFluidBlock.extractFluid(fluidStack, te.getLevel(), te.getPos(), poseStack, scale * 0.5f, 0.45f, 0));
            poseStack.popPose();
        }

    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(BlockEntityAutoLatexCollector tile, State state, float partialTicks, Vec3 cameraPosition,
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
