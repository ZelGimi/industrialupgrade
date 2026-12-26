package com.denfop.render.animation;

import com.denfop.blockentity.base.BlockEntityAntiMagnet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.denfop.render.base.WorldOverlayRenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class AntiMagnetRenderer implements BlockEntityRenderer<BlockEntityAntiMagnet, AntiMagnetRenderer.State> {
    private static final double TAU = Math.PI * 2;

    public AntiMagnetRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        // The original antenna is now a moving part, so keep it at normal terrain distances.
        return 256;
    }

    public static final class State extends BlockEntityRenderState {
        boolean visible;
        double now;
        Vec3 camera;
        BlockPos target;
        long tick;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockEntityAntiMagnet tile, State frame, float partial,
            Vec3 camera, @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, frame, partial, camera, breakProgress);
        frame.visible = tile.getLevel() != null;
        if (!frame.visible) {
            return;
        }
        frame.now = tile.getLevel().getGameTime() + partial;
        frame.camera = camera;
        frame.target = tile.getAntiMagnetVisualTarget();
        frame.tick = tile.getAntiMagnetVisualTick();
    }

    @Override
    public void submit(State frame, PoseStack pose, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (!frame.visible) {
            return;
        }
        Vec3 camera = frame.camera;
        int light = frame.lightCoords;
        int overlay = OverlayTexture.NO_OVERLAY;

        double now = frame.now;
        double time = now + (frame.blockPos.asLong() & 63);
        pose.pushPose();
        try {
            pose.translate(.5, 1.25, .5);
            pose.mulPose(Axis.YP.rotationDegrees((float) ((time * 2.5) % 360)));
            pose.translate(-.5, -1.25, -.5);
            collector.submitCustomGeometry(pose, EnvironmentalMachineParts.ANTENNA,
                    (placement, vertices) -> EnvironmentalMachineParts.antenna(vertices, placement, light, overlay));
        } finally {
            pose.popPose();
        }
        double distance = camera.distanceToSqr(frame.blockPos.getX() + .5, frame.blockPos.getY() + .5,
                frame.blockPos.getZ() + .5);
        if (distance >= 48 * 48) {
            return;
        }
        BlockPos target = frame.target;
        long tick = frame.tick;
        BlockPos origin = frame.blockPos;
        collector.submitCustomGeometry(pose, WorldOverlayRenderTypes.TRANSLUCENT_DEPTH, (placement, out) -> {
            int count = distance < 24 * 24 ? 20 : 12;
            for (int i = 0; i < 2; i++) {
                double p = (time / 48 + i * .5) % 1;
                ElementalGeometry.ring(out, placement, .28 + p * 1.15, 1.26 + p * .22, time * .025, TAU,
                        count, .008, 0x70BDEB, (float) (.34 * Math.sin(Math.PI * p)));
            }
            if (target == null || tick == Long.MIN_VALUE) {
                return;
            }
            double age = Math.max(0, now - tick);
            if (age >= 22 || distance >= 24 * 24) {
                return;
            }
            Vec3 start = new Vec3(.5, 1.26, .5);
            Vec3 delta = new Vec3(target.getX() - origin.getX(), target.getY() - origin.getY() - .76,
                    target.getZ() - origin.getZ());
            if (delta.lengthSqr() < .01) {
                return;
            }
            double phase = age / 22;
            double strength = Math.sin(Math.PI * phase);
            Vec3 from = start.add(delta.scale(Math.max(0, phase - .15)));
            Vec3 to = start.add(delta.scale(Math.min(1, phase + .10)));
            ElementalGeometry.tube(out, placement, from, to, .027, 0x9EDFFF, (float) (.8 * strength), 4);
            ElementalGeometry.ring(out, placement, .42 + 1.4 * phase, 1.28, 0, TAU,
                    24, .018, 0xB4E6FF, (float) (.7 * strength));
        });
    }
}
