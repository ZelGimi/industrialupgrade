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
import com.denfop.api.solar.EnumTypeParts;
import com.denfop.api.solar.ISolarItem;
import com.denfop.blockentity.panels.entity.BlockEntityMiniPanels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

public class TileEntityMiniPanelRender
        implements BlockEntityRenderer<BlockEntityMiniPanels, TileEntityMiniPanelRender.State> {

    private static final Map<Integer, ModelMiniPanelGlass> panelModels = new HashMap<>();
    private static final Map<Integer, BottomModel> bottomModels = new HashMap<>();
    private static final Identifier bottomTextures =
            Identifier.tryBuild(Constants.TEXTURES, "textures/block/admsp_bottom.png");
    private static final ModelMiniPanelGlass bonusPanel = new ModelMiniPanelGlass(10);
    private static final BottomModel bonusBottom = new BottomModel(10);

    public TileEntityMiniPanelRender(BlockEntityRendererProvider.Context context) {}

    private void prepareRenderState(
            BlockEntityMiniPanels te,
            float partialTicks,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int packedOverlay) {
        poseStack.pushPose();
        panelModels.clear();
        if (te.getBonus(EnumTypeParts.GENERATION) == 0) {
            for (int i = 0; i < 9; i++) {
                ItemStack stack = te.invSlotGlass.get(i);
                if (stack.isEmpty()) {
                    continue;
                }

                ModelMiniPanelGlass model =
                        panelModels.computeIfAbsent(i, ModelMiniPanelGlass::new);
                BottomModel model1 = bottomModels.computeIfAbsent(i, BottomModel::new);

                Identifier glassTexture = ((ISolarItem) stack.getItem()).getResourceLocation(0);

                bufferSource.geometry(
                        poseStack,
                        RenderTypes.entitySolid(glassTexture),
                        (placement, output) -> {
                            PoseStack local = new PoseStack();
                            local.last().set(placement);
                            model.renderToBuffer(
                                    local, output, packedLight, packedOverlay, 0xFFFFFFFF);
                        });

                bufferSource.geometry(
                        poseStack,
                        RenderTypes.entitySolid(bottomTextures),
                        (placement, output) -> {
                            PoseStack local = new PoseStack();
                            local.last().set(placement);
                            model1.renderToBuffer(
                                    local, output, packedLight, packedOverlay, 0xFFFFFFFF);
                        });
            }
        } else {
            ItemStack stack = te.invSlotGlass.get(0);
            Identifier glassTexture =
                    ((ISolarItem) stack.getItem()).getResourceLocation(stack.getDamageValue());

            bufferSource.geometry(
                    poseStack,
                    RenderTypes.entitySolid(glassTexture),
                    (placement, output) -> {
                        PoseStack local = new PoseStack();
                        local.last().set(placement);
                        bonusPanel.renderToBuffer(
                                local, output, packedLight, packedOverlay, 0xFFFFFFFF);
                    });

            bufferSource.geometry(
                    poseStack,
                    RenderTypes.entitySolid(bottomTextures),
                    (placement, output) -> {
                        PoseStack local = new PoseStack();
                        local.last().set(placement);
                        bonusBottom.renderToBuffer(
                                local, output, packedLight, packedOverlay, 0xFFFFFFFF);
                    });
        }

        poseStack.popPose();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntityMiniPanels tile,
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
