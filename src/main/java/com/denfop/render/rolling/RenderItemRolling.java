package com.denfop.render.rolling;

import com.denfop.blockentity.mechanism.BlockEntityRollingMachine;
import com.denfop.render.animation.PrimalMachineAnimation;
import com.denfop.render.animation.ManualWorkCycle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public class RenderItemRolling
        implements BlockEntityRenderer<BlockEntityRollingMachine, RenderItemRolling.State> {
    private final ItemModelResolver itemModels;

    public RenderItemRolling(BlockEntityRendererProvider.Context context) {
        this.itemModels = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityRollingMachine tile) {
        return PrimalMachineAnimation.bounds(tile);
    }

    @Override
    public void extractRenderState(
            BlockEntityRollingMachine tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        var stroke = tile.samplePrimalStroke(partialTicks);
        state.extractParts(
                tile,
                PrimalMachineAnimation.Machine.ROLLING,
                partialTicks,
                stroke == null ? 0 : stroke.phase());
        ItemStack input = tile.inputSlotA.get(0);
        ItemStack output = tile.outputSlot.get(0);
        state.inputCount = input.getCount();
        state.outputCount = output.getCount();
        state.eastWest = tile.getFacing() == Direction.EAST || tile.getFacing() == Direction.WEST;
        ItemStack workpiece = stroke == null ? input : stroke.item();
        state.workpieceIsBlock = workpiece.getItem() instanceof BlockItem;
        state.pressure = stroke == null ? 0 : (float) ManualWorkCycle.pressure(stroke.phase());
        state.yaw = PrimalMachineAnimation.yaw(tile.getFacing());
        itemModels.updateForTopItem(
                state.workpiece, workpiece, ItemDisplayContext.NONE, tile.getLevel(), null, 0);
        itemModels.updateForTopItem(
                state.input, input, ItemDisplayContext.GROUND, tile.getLevel(), null, 0);
        itemModels.updateForTopItem(
                state.output, output, ItemDisplayContext.GROUND, tile.getLevel(), null, 0);
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        state.submitParts(pose, collector);
        if (!state.workpiece.isEmpty()) {
            pose.pushPose();
            try {
                pose.translate(.5, 13.4 / 16, .5);
                pose.mulPose(Axis.YP.rotationDegrees(state.yaw));
                float height = (1.25F - .35F * state.pressure) / 16;
                pose.scale(
                        (3.8F - 2 * state.pressure) / 16,
                        state.workpieceIsBlock ? height : 16 * height,
                        (6 + 3 * state.pressure) / 16);
                if (!state.workpieceIsBlock) pose.mulPose(Axis.XP.rotationDegrees(90));
                state.workpiece.submit(
                        pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            } finally {
                pose.popPose();
            }
        }
        if (!state.input.isEmpty()) {
            if (state.inputCount > 1) {
                pose.pushPose();
                if (state.eastWest) {
                    pose.translate(0.5, 1.02, -0.1);
                    pose.mulPose(Axis.XP.rotationDegrees(90));
                } else {
                    pose.translate(0.1, 1.02, 0.5);
                    pose.mulPose(Axis.XP.rotationDegrees(90));
                    pose.mulPose(Axis.ZP.rotationDegrees(90));
                }
                for (int copy = 1; copy <= Math.min(16, state.inputCount - 1); copy++) {
                    pose.translate(0, 0, -0.0075);
                    state.input.submit(
                            pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                }
                pose.popPose();
            }
        }

        if (!state.output.isEmpty()) {
            pose.pushPose();
            if (state.eastWest) {
                pose.translate(0.49, 1.01, 0.81);
            } else {
                pose.translate(1.07, 1.01, 0.5);
            }
            pose.mulPose(Axis.XP.rotationDegrees(90));
            if (!state.eastWest) {
                pose.mulPose(Axis.ZP.rotationDegrees(90));
            }
            for (int copy = 0; copy < Math.min(16, state.outputCount); copy++) {
                pose.translate(0, 0, -0.0075);
                state.output.submit(
                        pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            }
            pose.popPose();
        }
    }

    public static final class State extends PrimalMachineAnimation.State {
        private final ItemStackRenderState input = new ItemStackRenderState();
        private final ItemStackRenderState output = new ItemStackRenderState();
        private int inputCount;
        private int outputCount;
        private boolean eastWest;
        private final ItemStackRenderState workpiece = new ItemStackRenderState();
        private boolean workpieceIsBlock;
        private float pressure;
        private float yaw;
    }
}
