package com.denfop.render.mini_smeltery;

import com.denfop.blockentity.mechanism.BlockEntityMiniSmeltery;
import com.denfop.render.RenderFluidBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class RenderMiniSmeltery implements BlockEntityRenderer<BlockEntityMiniSmeltery, RenderMiniSmeltery.State> {
    private final ItemModelResolver items;

    public RenderMiniSmeltery(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityMiniSmeltery tile) {
        return new AABB(tile.getBlockPos()).expandTowards(0.0, 1.0, 0.0);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public void extractRenderState(BlockEntityMiniSmeltery tile, State state, float partialTicks, Vec3 cameraPosition,
                                   @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        var tank = tile.fluidTank1;
        var fluid = tank.getFluid();
        float height = (float) (tank.getFluidAmount() - 90) / tank.getCapacity();
        state.tank = height <= 0 ? null : RenderFluidBlock.extractFluid(fluid, tile.getLevel(), state.blockPos, new PoseStack(), height, 0.82F);
        state.mold = tile.outputSlot.isEmpty() ? RenderFluidBlock.extractFluid(fluid, tile.getLevel(), state.blockPos, new PoseStack(), 0.15F, 0.95F, 1) : null;
        state.eastWest = tile.getFacing().getAxis() == Direction.Axis.X;
        items.updateForTopItem(state.output, tile.outputSlot.get(0), ItemDisplayContext.GROUND, tile.getLevel(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.tank != null) {
            pose.pushPose();
            pose.translate(0.175, 0, 0.175);
            state.tank.submit(pose, collector);
            pose.popPose();
        }
        if (state.mold != null) {
            pose.pushPose();
            pose.translate(0.04, 0.975, 0.04);
            state.mold.submit(pose, collector);
            pose.popPose();
        }
        if (!state.output.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5, 0.93, 0.25);
            if (state.eastWest) {
                pose.translate(0.25, 0, 0.25);
            }
            pose.mulPose(Axis.XP.rotationDegrees(90));
            if (state.eastWest) {
                pose.mulPose(Axis.ZP.rotationDegrees(90));
            }
            pose.scale(2, 2, 2);
            state.output.submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemStackRenderState output = new ItemStackRenderState();
        private @Nullable RenderFluidBlock.FluidRenderState tank;
        private @Nullable RenderFluidBlock.FluidRenderState mold;
        private boolean eastWest;
    }
}
