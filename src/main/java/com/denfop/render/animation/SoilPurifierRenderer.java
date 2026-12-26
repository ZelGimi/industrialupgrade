package com.denfop.render.animation;

import com.denfop.blockentity.mechanism.BlockEntityPurifierSoil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.denfop.render.base.WorldOverlayRenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;

public final class SoilPurifierRenderer implements BlockEntityRenderer<BlockEntityPurifierSoil, SoilPurifierRenderer.State> {
    private static final double TAU = Math.PI * 2;

    public SoilPurifierRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        return 48;
    }

    public static final class State extends BlockEntityRenderState {
        boolean visible;
        double now;
        Vec3 camera;
        long tick;
        int packed;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockEntityPurifierSoil tile, State frame, float partial,
            Vec3 camera, @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, frame, partial, camera, breakProgress);
        frame.visible = tile.getLevel() != null;
        if (!frame.visible) {
            return;
        }
        frame.now = tile.getLevel().getGameTime() + partial;
        frame.camera = camera;
        frame.tick = tile.getSoilVisualTick();
        frame.packed = tile.getSoilVisualState();
    }

    @Override
    public void submit(State frame, PoseStack pose, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (!frame.visible) {
            return;
        }
        Vec3 camera = frame.camera;
        int light = frame.lightCoords;
        int overlay = OverlayTexture.NO_OVERLAY;

        if (frame.tick == Long.MIN_VALUE) {
            return;
        }
        double now = frame.now;
        double age = Math.max(0, now - frame.tick);
        if (age >= 20) {
            return;
        }
        double phase = age / 20;
        double pulse = Math.sin(Math.PI * phase);
        int state = frame.packed;
        double intensity = .55 + .045 * Math.min(10, state & 15);
        double stroke = .20 + .30 * pulse;

        pose.pushPose();
        try {
            pose.translate(0, stroke, 0);
            collector.submitCustomGeometry(pose, EnvironmentalMachineParts.SOIL_ACTIVE,
                    (placement, vertices) -> EnvironmentalMachineParts.collar(vertices, placement, light, overlay));
        } finally {
            pose.popPose();
        }

        double distance = camera.distanceToSqr(frame.blockPos.getX() + .5, frame.blockPos.getY() + .5,
                    frame.blockPos.getZ() + .5);
        collector.submitCustomGeometry(pose, WorldOverlayRenderTypes.TRANSLUCENT_DEPTH, (placement, out) -> {
            for (int i = 0; i < 4; i++) {
                double x = (i & 1) == 0 ? .15625 : .84375;
                double z = (i & 2) == 0 ? .15625 : .84375;
                double p = (phase * 1.4 + i / 4.0) % 1;
                double y = .20 + p * .36;
                float alpha = (float) (.63 * intensity * pulse);
                ElementalGeometry.tube(out, placement, new Vec3(x - .098, y, z - .098),
                        new Vec3(x + .098, y, z - .098), .009, 0x6CEB82, alpha, 4);
                ElementalGeometry.tube(out, placement, new Vec3(x + .098, y, z - .098),
                        new Vec3(x + .098, y, z + .098), .009, 0x6CEB82, alpha, 4);
                ElementalGeometry.tube(out, placement, new Vec3(x + .098, y, z + .098),
                        new Vec3(x - .098, y, z + .098), .009, 0x6CEB82, alpha, 4);
                ElementalGeometry.tube(out, placement, new Vec3(x - .098, y, z + .098),
                        new Vec3(x - .098, y, z - .098), .009, 0x6CEB82, alpha, 4);
            }

            if (distance >= 24 * 24) {
                return;
            }
            // Local visual wave only, never a change to the affected chunk or its blocks.
            ElementalGeometry.ring(out, placement, .36 + phase * (1.15 + .5 * intensity), .025, 0, TAU,
                    24, .012, 0x58D775, (float) (.6 * intensity * pulse));
            for (int i = 0; i < 8; i++) {
                double p = (phase + i / 8.0) % 1;
                double a = i * TAU / 8 + p * .5;
                Vec3 point = ElementalGeometry.polar(.74 - .58 * p, .045 + .38 * p, a);
                ElementalGeometry.spark(out, placement, point, .015 + .012 * intensity, 0xA18462,
                        (float) (.75 * intensity * Math.sin(Math.PI * p) * pulse));
            }
            if ((state & 16) != 0) {
                for (int i = 0; i < 3; i++) {
                    double p = (phase + i / 3.0) % 1;
                    Vec3 point = new Vec3(.42 + .08 * i + .05 * p, 1.02 + p * .32, .50 + .03 * Math.sin(p * TAU));
                    ElementalGeometry.spark(out, placement, point, .022 + p * .012, 0xA0A3A1,
                            (float) (.22 * intensity * (1 - p) * pulse));
                }
            }
        });
    }
}
