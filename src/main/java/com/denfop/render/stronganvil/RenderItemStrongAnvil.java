package com.denfop.render.stronganvil;

import com.denfop.blockentity.base.BlockEntityStrongAnvil;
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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class RenderItemStrongAnvil implements BlockEntityRenderer<BlockEntityStrongAnvil, RenderItemStrongAnvil.State> {
    private final ItemModelResolver itemModels;

    public RenderItemStrongAnvil(BlockEntityRendererProvider.Context context) {
        this.itemModels = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockEntityStrongAnvil tile, State state, float partialTicks,
                                   Vec3 cameraPosition, @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        ItemStack input = tile.inputSlotA.get(0);
        ItemStack output = tile.outputSlot.get(0);
        state.inputCount = input.getCount();
        state.outputCount = output.getCount();
        state.eastWest = tile.facing == 5 || tile.facing == 4;
        itemModels.updateForTopItem(state.input, input, ItemDisplayContext.GROUND, tile.getLevel(), null, 0);
        itemModels.updateForTopItem(state.output, output, ItemDisplayContext.GROUND, tile.getLevel(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.input.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5, 1, 0.3);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            state.input.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);

            if (state.eastWest) {
                pose.translate(0, -1, -0.05);
            } else {
                pose.translate(-1, 0, -0.05);
            }
            for (int copy = 1; copy < state.inputCount; copy++) {
                pose.translate(0, 0, -0.0075);
                state.input.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            }
            pose.popPose();
        }

        if (!state.output.isEmpty()) {
            pose.pushPose();
            pose.translate(1.3, 1.0, 0.4);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            if (state.eastWest) {
                pose.translate(-0.75, 1, 0);
            }
            for (int copy = 0; copy < state.outputCount; copy++) {
                pose.translate(0, 0, -0.0075);
                state.output.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            }
            pose.popPose();
        }
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemStackRenderState input = new ItemStackRenderState();
        private final ItemStackRenderState output = new ItemStackRenderState();
        private int inputCount;
        private int outputCount;
        private boolean eastWest;
    }
}
