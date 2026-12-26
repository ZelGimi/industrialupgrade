package com.denfop.render.storage;

import com.denfop.api.storage.cell.DriveVisualState;
import com.denfop.blockentity.storage.BlockEntityEntityStorageCells;
import com.denfop.render.animation.ElementalGeometry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.denfop.render.base.WorldOverlayRenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;

public final class StorageDriveRenderer implements BlockEntityRenderer<BlockEntityEntityStorageCells, StorageDriveRenderer.State> {
    private static final int[] COLORS = {0, 0x45E875, 0xFFD248, 0xFF4248};
    private static final Vec3[][] DOTS = new Vec3[25][4];

    static {
        for (int i = 0; i < DOTS.length; i++) {
            double x = (13.5 + (i % 5) * 9) / 64.0 - 0.5;
            double y = 0.5 - (13.5 + (i / 5) * 9) / 64.0;
            double r = 1.2 / 64.0;
            DOTS[i][0] = new Vec3(x - r, y - r, 0);
            DOTS[i][1] = new Vec3(x + r, y - r, 0);
            DOTS[i][2] = new Vec3(x + r, y + r, 0);
            DOTS[i][3] = new Vec3(x - r, y + r, 0);
        }
    }

    public StorageDriveRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        return 32;
    }

    public static final class State extends BlockEntityRenderState {
        boolean visible;
        double now;
        Vec3 camera;
        Direction facing;
        long states;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockEntityEntityStorageCells tile, State frame, float partial,
            Vec3 camera, @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, frame, partial, camera, breakProgress);
        frame.visible = tile.getLevel() != null;
        if (!frame.visible) {
            return;
        }
        frame.now = tile.getLevel().getGameTime() + partial;
        frame.camera = camera;
        frame.facing = tile.getFacing();
        frame.states = tile.getDriveVisualState();
    }

    @Override
    public void submit(State frame, PoseStack pose, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (!frame.visible) {
            return;
        }
        Vec3 camera = frame.camera;

        long states = frame.states;
        if (states == 0) {
            return;
        }
        var facing = frame.facing;
        double dx = camera.x - frame.blockPos.getX() - .5;
        double dz = camera.z - frame.blockPos.getZ() - .5;
        if (dx * facing.getStepX() + dz * facing.getStepZ() < .48) {
            return;
        }
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
            pose.translate(0, 0, .502);
            collector.submitCustomGeometry(pose, WorldOverlayRenderTypes.TRANSLUCENT_DEPTH, (placement, out) -> {
                for (int i = 0; i < 25; i++) {
                    int state = DriveVisualState.at(states, i);
                    if (state == 0) {
                        continue;
                    }
                    Vec3[] dot = DOTS[i];
                    ElementalGeometry.quad(out, placement, dot[0], dot[1], dot[2], dot[3], COLORS[state], 1f);
                }
            });
        } finally {
            pose.popPose();
        }
    }
}
