package com.denfop.render.rocketpad;

import com.denfop.api.space.rovers.api.IRoversItem;
import com.denfop.blockentity.mechanism.BlockEntityRocketLaunchPad;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.world.item.ItemDisplayContext.GROUND;

public class RocketPadRender implements BlockEntityRenderer<BlockEntityRocketLaunchPad, RocketPadRender.State> {
    private final ItemModelResolver items;

    public RocketPadRender(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityRocketLaunchPad tile) {
        var pos = tile.getBlockPos();
        return new AABB(pos).expandTowards(0.0, 3.0, 0.0).inflate(1.0, 0.0, 1.0);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return RocketHighModels.VIEW_DISTANCE;
    }

    @Override
    public void extractRenderState(BlockEntityRocketLaunchPad tile, State state, float partialTicks, Vec3 cameraPosition,
                                   @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.model.clear();
        if (tile.getLevel() == null || RocketLaunchHigh.onPad(tile.getLevel(), tile.getBlockPos())
                || !(tile.roverSlot.get(0).getItem() instanceof IRoversItem rover)) {
            return;
        }

        var pad = tile.getBlockPos();
        double distance = cameraPosition.distanceToSqr(pad.getX() + .5,
                pad.getY() + RocketHighModels.PAD_HEIGHT, pad.getZ() + .5);
        if (distance > RocketHighModels.VIEW_DISTANCE * RocketHighModels.VIEW_DISTANCE) {
            return;
        }

        state.tier = rover.getLevel().ordinal() + 1;
        var stack = RocketHighModels.forDistance(state.tier, DataRocket.modelFor(rover), distance);
        items.updateForTopItem(state.model, stack, GROUND, tile.getLevel(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.model.isEmpty()) {
            return;
        }
        pose.pushPose();
        try {
            pose.translate(.5, RocketHighModels.PAD_HEIGHT, .5);
            RocketHighModels.applyModelTransform(pose, state.tier);
            state.model.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        } finally {
            pose.popPose();
        }
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemStackRenderState model = new ItemStackRenderState();
        private int tier;
    }
}
