package com.denfop.render.steam_turbine_tank;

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


import com.denfop.blockentity.mechanism.steamturbine.tank.BlockEntityBaseSteamTurbineTank;
import com.denfop.render.RenderFluidBlock;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.neoforged.neoforge.fluids.FluidStack;

public class TileEntityRenderSteamTurbineTank implements BlockEntityRenderer<BlockEntityBaseSteamTurbineTank, TileEntityRenderSteamTurbineTank.State> {

    private final BlockEntityRendererProvider.Context context;

    public TileEntityRenderSteamTurbineTank(BlockEntityRendererProvider.Context context) {
        this.context = context;
    }

    private void prepareRenderState(
            BlockEntityBaseSteamTurbineTank tile,
            float partialTicks,
            PoseStack poseStack,
            State buffer,
            int combinedLight,
            int combinedOverlay
    ) {
        FluidStack fluidStack = tile.getTank().getFluid();
        if (fluidStack.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        float scale = fluidStack.getAmount() / (float) tile.getTank().getCapacity();
        poseStack.translate(0.04 + 0.05, 0, 0.04 + 0.05);
        poseStack.scale(0.95f, 0.95f * scale, 0.95f);
        buffer.fluids.add(RenderFluidBlock.extractFluid(fluidStack, tile.getLevel(), tile.getPos(), poseStack, 0.95f * scale, 0.95f));
        poseStack.popPose();
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(BlockEntityBaseSteamTurbineTank tile, State state, float partialTicks, Vec3 cameraPosition,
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
