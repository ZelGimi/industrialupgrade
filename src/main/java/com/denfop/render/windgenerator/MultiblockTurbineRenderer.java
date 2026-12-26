package com.denfop.render.windgenerator;

import com.denfop.api.windsystem.IWindMechanism;
import com.denfop.api.windsystem.WindRotor;
import com.denfop.blockentity.hydroturbine.BlockEntityHydroTurbineController;
import com.denfop.blockentity.mechanism.multiblocks.base.BlockEntityMultiBlockBase;
import com.denfop.blockentity.windturbine.BlockEntityWindTurbineController;
import com.denfop.render.water.WaterRotorDamageProfile;
import com.denfop.render.water.WaterRotorModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public final class MultiblockTurbineRenderer<T extends BlockEntityMultiBlockBase & IWindMechanism>
        implements BlockEntityRenderer<T, MultiblockTurbineRenderer.State> {
    private final RotorGeometry<T> geometry;

    private MultiblockTurbineRenderer(RotorGeometry<T> geometry) {
        this.geometry = geometry;
    }

    public static MultiblockTurbineRenderer<BlockEntityWindTurbineController> wind(
            BlockEntityRendererProvider.Context context) {
        Map<Integer, RotorModel> models = new HashMap<>();
        return new MultiblockTurbineRenderer<>(
                (tile, light, animationTime, spinning) -> {
                    RotorModel model =
                            models.computeIfAbsent(tile.getRotorDiameter(), RotorModel::new);
                    RotorDamageProfile damage = RotorDamageProfile.resolve(tile);
                    return (placement, vertices) -> {
                        PoseStack local = new PoseStack();
                        local.last().set(placement);
                        model.renderDamagedRotor(
                                local,
                                vertices,
                                light,
                                OverlayTexture.NO_OVERLAY,
                                damage,
                                animationTime,
                                spinning);
                    };
                });
    }

    public static MultiblockTurbineRenderer<BlockEntityHydroTurbineController> hydro(
            BlockEntityRendererProvider.Context context) {
        Map<Integer, WaterRotorModel> models = new HashMap<>();
        return new MultiblockTurbineRenderer<>(
                (tile, light, animationTime, spinning) -> {
                    WaterRotorModel model =
                            models.computeIfAbsent(tile.getRotorDiameter(), WaterRotorModel::new);
                    WaterRotorDamageProfile damage = WaterRotorDamageProfile.resolve(tile);
                    return (placement, vertices) -> {
                        PoseStack local = new PoseStack();
                        local.last().set(placement);
                        model.renderDamagedRotor(
                                local,
                                vertices,
                                light,
                                OverlayTexture.NO_OVERLAY,
                                damage,
                                animationTime,
                                spinning);
                    };
                });
    }

    @Override
    public AABB getRenderBoundingBox(T tile) {
        return new AABB(tile.getBlockPos())
                .inflate(0.75 + Math.max(0, tile.getRotorDiameter()) * 0.5);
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
    public boolean shouldRender(T tile, Vec3 cameraPosition) {
        return tile.isFull();
    }

    @Override
    public void extractRenderState(
            T tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        state.geometry = null;
        Level level = tile.getLevel();
        WindRotor rotor = tile.getRotor();
        ItemStack stack = tile.getItemStack();
        Identifier texture = tile.getRotorRenderTexture();
        if (level == null
                || tile.getRotorDiameter() <= 0
                || rotor == null
                || stack.isEmpty()
                || texture == null) {
            return;
        }

        boolean broken = rotor.getCustomDamage(stack) >= rotor.getMaxCustomDamage(stack);
        boolean active = tile.getSpace() && !Minecraft.getInstance().isPaused();
        state.facing = tile.getFacing();
        float angle = tile.getAngle();
        state.angle = active && !broken ? angle : 0;
        state.type = RenderTypes.entityCutout(texture);
        int light = LevelRenderer.getLightCoords(level, tile.getBlockPos().relative(state.facing));
        state.geometry =
                geometry.prepare(
                        tile, light, level.getGameTime() + partialTicks, active && !broken);
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.geometry == null) return;
        pose.pushPose();
        try {
            Direction facing = state.facing;
            pose.translate(
                    0.5F + facing.getStepX() * 0.35F, 0.5F, 0.5F + facing.getStepZ() * 0.35F);
            switch (facing) {
                case NORTH -> pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
                case EAST -> pose.mulPose(Axis.YP.rotationDegrees(-180.0F));
                case SOUTH -> pose.mulPose(Axis.YP.rotationDegrees(-270.0F));
                case UP -> pose.mulPose(Axis.ZP.rotationDegrees(-90.0F));
                case DOWN -> pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
                case WEST -> {}
            }
            pose.mulPose(Axis.XP.rotationDegrees(state.angle));
            pose.translate(-0.2F, 0.0F, 0.0F);
            collector.submitCustomGeometry(pose, state.type, state.geometry);
        } finally {
            pose.popPose();
        }
    }

    public static final class State extends BlockEntityRenderState {
        private Direction facing;
        private float angle;
        private RenderType type;
        private @Nullable CustomGeometryRenderer geometry;
    }

    @FunctionalInterface
    private interface RotorGeometry<T> {
        CustomGeometryRenderer prepare(T tile, int light, float animationTime, boolean spinning);
    }
}
