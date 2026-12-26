package com.denfop.render.panel;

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
import net.minecraft.client.renderer.rendertype.RenderType;

import com.denfop.Constants;
import com.denfop.blockentity.panels.entity.BlockEntitySolarPanel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

public class TileEntitySolarPanelRender
        implements BlockEntityRenderer<BlockEntitySolarPanel, TileEntitySolarPanelRender.State> {

    public static final Identifier texture =
            Identifier.tryBuild(Constants.TEXTURES, "textures/models/pollution.png");
    private final BlockEntityRendererProvider.Context contex;
    private float rotation = 0;
    private float prevRotation = 0;
    private Map<BlockPos, DataPollution> entries = new HashMap<>();

    public TileEntitySolarPanelRender(BlockEntityRendererProvider.Context context) {
        this.contex = context;
    }

    private void prepareRenderState(
            BlockEntitySolarPanel te,
            float partialTicks,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int packedOverlay) {
        if (!te.canRender()) {
            return;
        }
        poseStack.pushPose();
        DataPollution dataPollution = entries.get(te.getBlockPos());
        if (dataPollution == null) {
            dataPollution =
                    new DataPollution(
                            te.timer.getIndexWork(),
                            new PollutionModel(te.getWorld().getRandom(), te.timer.getIndexWork()));
            entries.put(te.getBlockPos(), dataPollution);
        }

        if (dataPollution.getIndex() != te.timer.getIndexWork()) {
            dataPollution.setIndex(te.timer.getIndexWork());
            dataPollution.setModel(null);
        }
        if (dataPollution.getModel() == null) {
            dataPollution.setModel(
                    new PollutionModel(te.getWorld().getRandom(), te.timer.getIndexWork()));
        }
        var model = dataPollution.getModel();
        bufferSource.geometry(
                poseStack,
                RenderTypes.entityCutoutCull(texture),
                (placement, output) -> {
                    PoseStack local = new PoseStack();
                    local.last().set(placement);
                    model.renderToBuffer(local, output, packedLight, packedOverlay, 0xFFFFFFFF);
                });
        poseStack.popPose();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntitySolarPanel tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        state.geometry.clear();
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
        for (var part : state.geometry) {
            pose.pushPose();
            try {
                pose.mulPose(part.transform());
                collector.submitCustomGeometry(pose, part.type(), part.renderer());
            } finally {
                pose.popPose();
            }
        }
    }

    public static final class State extends BlockEntityRenderState {
        private final List<GeometryPlacement> geometry = new ArrayList<>();

        private void geometry(
                PoseStack pose,
                RenderType type,
                SubmitNodeCollector.CustomGeometryRenderer renderer) {
            geometry.add(new GeometryPlacement(new Matrix4f(pose.last().pose()), type, renderer));
        }
    }

    private record GeometryPlacement(
            Matrix4f transform,
            RenderType type,
            SubmitNodeCollector.CustomGeometryRenderer renderer) {}
}
