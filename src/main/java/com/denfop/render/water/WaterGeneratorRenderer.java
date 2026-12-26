package com.denfop.render.water;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.rendertype.RenderType;

import com.denfop.api.windsystem.IWindMechanism;
import com.denfop.api.windsystem.WindRotor;
import com.denfop.blockentity.mechanism.water.BlockEntityBaseWaterGenerator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;

import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

public class WaterGeneratorRenderer
        implements BlockEntityRenderer<
                BlockEntityBaseWaterGenerator, WaterGeneratorRenderer.State> {

    private static final Map<Integer, WaterRotorModel> ROTOR_MODELS = new HashMap<>();

    public WaterGeneratorRenderer(BlockEntityRendererProvider.Context context) {}

    private void prepareRenderState(
            BlockEntityBaseWaterGenerator tile,
            float partialTicks,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int packedOverlay) {
        IWindMechanism mechanism = tile;
        WindRotor rotor = tile.getRotor();
        Identifier rotorTexture = mechanism.getRotorRenderTexture();

        int diameter = mechanism.getRotorDiameter();
        if (diameter <= 0) {
            diameter = 3;
        }

        if (rotor == null || rotorTexture == null || tile.slot.get(0).isEmpty()) {
            return;
        }

        WaterRotorModel model = ROTOR_MODELS.computeIfAbsent(diameter, WaterRotorModel::new);
        WaterRotorDamageProfile damageProfile = WaterRotorDamageProfile.resolve(tile);

        float angle = mechanism.getAngle();
        Direction facing = mechanism.getFacing();

        boolean rotorBroken =
                rotor.getMaxCustomDamage(tile.slot.get(0)) - rotor.getCustomDamage(tile.slot.get(0))
                        <= 0;
        boolean spinning = false;

        poseStack.pushPose();
        poseStack.translate(0.0D, 0.5D, 0.0D);

        switch (facing) {
            case NORTH -> poseStack.translate(0.5D, 0.0D, 0.0D);
            case EAST -> poseStack.translate(1.0D, 0.0D, 0.5D);
            case SOUTH -> poseStack.translate(0.5D, 0.0D, 1.0D);
            case WEST -> poseStack.translate(0.0D, 0.0D, 0.5D);
            case UP, DOWN -> poseStack.translate(0.5D, 0.0D, 0.5D);
        }

        switch (facing) {
            case NORTH -> poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
            case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(-180.0F));
            case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(-270.0F));
            case UP -> poseStack.mulPose(Axis.ZP.rotationDegrees(-90.0F));
            case DOWN -> poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
            default -> {}
        }

        if (mechanism.getSpace()) {
            if (rotorBroken) {
                angle = 0.0F;
            }

            if (!Minecraft.getInstance().isPaused()) {
                poseStack.mulPose(Axis.XP.rotationDegrees(angle));
                spinning = !rotorBroken;
            }
        }

        poseStack.translate(-0.2F, 0.0F, 0.0F);

        float animationTime =
                tile.getLevel() != null
                        ? tile.getLevel().getGameTime() + partialTicks
                        : partialTicks;
        boolean renderSpinning = spinning;
        bufferSource.geometry(
                poseStack,
                RenderTypes.entityCutout(rotorTexture),
                (placement, output) -> {
                    PoseStack local = new PoseStack();
                    local.last().set(placement);
                    model.renderDamagedRotor(
                            local,
                            output,
                            packedLight,
                            OverlayTexture.NO_OVERLAY,
                            damageProfile,
                            animationTime,
                            renderSpinning);
                });

        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityBaseWaterGenerator tile) {
        int diameter = tile.getRotorDiameter();
        return new AABB(tile.getBlockPos()).inflate(0.75 + (diameter > 0 ? diameter : 3) * 0.5);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntityBaseWaterGenerator tile,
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
