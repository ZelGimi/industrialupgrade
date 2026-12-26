package com.denfop.render.steam;

import com.denfop.api.steam.ISteamBlade;
import com.denfop.blockentity.mechanism.steamturbine.IRod;
import com.denfop.blockentity.mechanism.steamturbine.controller.BlockEntityBaseSteamTurbineController;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class SteamTurbineRotorRenderer
        implements BlockEntityRenderer<
                BlockEntityBaseSteamTurbineController, SteamTurbineRotorRenderer.State> {
    private final SteamRod model = new SteamRod(2);
    private final Map<Direction, List<BlockPos>> offsets = new EnumMap<>(Direction.class);

    public SteamTurbineRotorRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityBaseSteamTurbineController tile) {
        BlockPos pos = tile.getBlockPos();
        AABB bounds = new AABB(pos);
        if (tile.isFull()) {
            for (BlockPos offset : rodOffsets(tile)) {
                bounds = bounds.minmax(new AABB(pos.offset(offset)).inflate(1.25));
            }
        }
        return bounds;
    }

    private List<BlockPos> rodOffsets(BlockEntityBaseSteamTurbineController tile) {
        return offsets.computeIfAbsent(
                tile.getFacing(),
                facing ->
                        tile.getMultiBlockStucture()
                                .getPosFromClass(facing, BlockPos.ZERO, IRod.class));
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public boolean shouldRender(BlockEntityBaseSteamTurbineController tile, Vec3 cameraPosition) {
        return tile.isFull();
    }

    @Override
    public void extractRenderState(
            BlockEntityBaseSteamTurbineController tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        state.rods.clear();
        Level level = tile.getLevel();
        if (level == null) return;
        state.facing = tile.getFacing();
        state.angle = tile.getAngle();
        for (BlockPos offset : rodOffsets(tile)) {
            BlockPos pos = tile.getBlockPos().offset(offset);
            if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof IRod rod))
                continue;
            List<RenderType> blades = new ArrayList<>();
            for (ISteamBlade blade : rod.getRods()) {
                Identifier texture = blade.getTexture();
                if (texture != null) blades.add(RenderTypes.entityCutoutCull(texture));
            }
            if (!blades.isEmpty()) {
                state.rods.add(new Rod(offset, LevelRenderer.getLightCoords(level, pos), blades));
            }
        }
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Direction facing = state.facing;
        for (Rod rod : state.rods) {
            BlockPos offset = rod.offset();
            pose.pushPose();
            try {
                pose.translate(offset.getX() + 0.5F, offset.getY(), offset.getZ() + 0.5F);
                switch (facing) {
                    case NORTH, SOUTH -> {
                        pose.translate(0, 0.5F, 0);
                        pose.mulPose(Axis.ZP.rotationDegrees(state.angle));
                        pose.mulPose(Axis.YP.rotationDegrees(-90));
                    }
                    case EAST, WEST -> {
                        pose.translate(facing == Direction.WEST ? 0.25F : 0, 0.5F, 0);
                        pose.mulPose(Axis.XP.rotationDegrees(state.angle));
                    }
                    case UP, DOWN -> {}
                }
                for (RenderType blade : rod.blades()) {
                    pose.mulPose(Axis.XP.rotationDegrees(90));
                    model.submit(pose, collector, blade, rod.light());
                }
            } finally {
                pose.popPose();
            }
        }
    }

    public static final class State extends BlockEntityRenderState {
        private final List<Rod> rods = new ArrayList<>();
        private Direction facing;
        private float angle;
    }

    private record Rod(BlockPos offset, int light, List<RenderType> blades) {}
}
