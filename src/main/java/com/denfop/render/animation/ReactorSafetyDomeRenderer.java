package com.denfop.render.animation;

import com.denfop.blockentity.mechanism.BlockEntityReactorSafetyDoom;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.denfop.render.base.WorldOverlayRenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class ReactorSafetyDomeRenderer implements BlockEntityRenderer<BlockEntityReactorSafetyDoom, ReactorSafetyDomeRenderer.State> {
    private static final Vec3 EMITTER = new Vec3(.5, 1.04, .5);
    private static final int TEAL = 0x37DECD;
    private static final int RADIATION = 0xA7EE69;
    private static final int FULL = 0xFF5350;

    public ReactorSafetyDomeRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        return 64;
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    public static final class State extends BlockEntityRenderState {
        boolean visible;
        double now;
        Vec3 camera;
        long tick;
        boolean working, full;
        long[] sources;
        int[] strengths;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockEntityReactorSafetyDoom tile, State frame, float partial,
            Vec3 camera, @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, frame, partial, camera, breakProgress);
        frame.visible = tile.getLevel() != null;
        if (!frame.visible) {
            return;
        }
        frame.now = tile.getLevel().getGameTime() + partial;
        frame.camera = camera;
        frame.tick = tile.getDomeVisualTick();
        frame.working = tile.isDomeVisualWorking();
        frame.full = tile.isDomeVisualFull();
        frame.sources = tile.getDomeVisualSources();
        frame.strengths = tile.getDomeVisualStrengths();
    }

    @Override
    public void submit(State frame, PoseStack pose, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (!frame.visible) {
            return;
        }
        Vec3 camera = frame.camera;

        if (frame.tick == Long.MIN_VALUE) {
            return;
        }
        double now = frame.now;
        double age = Math.max(0, now - frame.tick);
        if (age > 105) {
            return;
        }
        boolean working = frame.working;
        boolean full = frame.full;
        if (!working && !full) {
            return;
        }
        Vec3 origin = Vec3.atLowerCornerOf(frame.blockPos);
        double distance = camera.distanceToSqr(origin);
        boolean near = distance < 24 * 24;
        long[] sources = frame.sources;
        int[] strengths = frame.strengths;
        collector.submitCustomGeometry(pose, WorldOverlayRenderTypes.TRANSLUCENT_DEPTH, (placement, out) -> {

            double grow = smooth(age / 14);
            double fade = 1 - smooth((age - 76) / 24);
            float intensity = working ? (float) (grow * fade) : 0;
            if (intensity > .005f) {
                for (int i = 0; i < 2; i++) {
                    double phase = (age * .035 + i / 2.0) % 1;
                    double r = .18 + .34 * Math.sin(Math.PI * phase);
                    double y = 1.07 + phase * .74 * grow;
                    ElementalGeometry.ring(out, placement, r, y, (i == 0 ? 1 : -1) * age * .09,
                            Math.PI * 1.7, near ? 20 : 10, .012, TEAL, intensity * (float) (.7 * (1 - phase)));
                }
                ElementalGeometry.spark(out, placement, EMITTER.add(0, .10, 0),
                        .065 + .025 * Math.sin(age * .25), TEAL, intensity);
                for (int i = 0; i < 4; i++) {
                    double phase = (age * .06 + i * .25) % 1;
                    double y = .21 + phase * .55;
                    sidePulse(out, placement, i, y, TEAL, (float) (intensity * Math.sin(Math.PI * phase) * .60));
                }
                int count = Math.min(near ? 8 : 4, Math.min(sources.length, strengths.length));
                for (int i = 0; i < count; i++) {
                    BlockPos source = BlockPos.of(sources[i]);
                    Vec3 start = Vec3.atCenterOf(source).add(0, .6, 0).subtract(origin);
                    if (start.distanceToSqr(EMITTER) > 56 * 56 || start.distanceToSqr(EMITTER) < .01) {
                        continue;
                    }
                    double power = Math.max(.15, Math.min(1, strengths[i] / 100.0));
                    stream(out, placement, start, age, intensity * (float) power, i, near);
                }
            }
            if (full) {
                float alert = (float) (.36 + .32 * (.5 + .5 * Math.sin(now * .17)));
                ElementalGeometry.ring(out, placement, .29, 1.025, 0, Math.PI * 2, near ? 24 : 12, .015, FULL, alert);
            }
        });
    }

    private static double smooth(double value) {
        double t = Math.max(0, Math.min(1, value));
        return t * t * (3 - 2 * t);
    }

    private static Vec3 curve(Vec3 from, double u) {
        double h = Math.min(4, from.distanceTo(EMITTER) * .12);
        return from.add(EMITTER.subtract(from).scale(u)).add(0, Math.sin(Math.PI * u) * h, 0);
    }

    private static void stream(VertexConsumer out, PoseStack.Pose pose, Vec3 from, double age, float power,
            int seed, boolean near) {
        if (age < 12 || age > 80 || power < .01f) {
            return;
        }
        int segments = near ? 12 : 6;
        for (int i = 0; i < segments; i++) {
            double a = i / (double) segments;
            double b = (i + 1) / (double) segments;
            ElementalGeometry.tube(out, pose, curve(from, a), curve(from, b), .012,
                    RADIATION, power * .15f, 4);
        }
        for (int i = 0; i < (near ? 3 : 1); i++) {
            double u = ((age - 12) / 33.0 + i / 3.0 + seed * .113) % 1;
            Vec3 a = curve(from, u);
            Vec3 b = curve(from, Math.min(1, u + .045));
            ElementalGeometry.tube(out, pose, a, b, .038, RADIATION, power * .73f, 4);
            if (near) {
                ElementalGeometry.spark(out, pose, b, .036, TEAL, power * .65f);
            }
        }
    }

    private static void sidePulse(VertexConsumer out, PoseStack.Pose pose, int side, double y, int rgb, float alpha) {
        double a = .20, b = .80, p = -.002, q = 1.002, h = .018;
        Vec3 v1, v2, v3, v4;
        if (side < 2) {
            double z = side == 0 ? p : q;
            v1 = new Vec3(a, y - h, z);
            v2 = new Vec3(b, y - h, z);
            v3 = new Vec3(b, y + h, z);
            v4 = new Vec3(a, y + h, z);
        } else {
            double x = side == 2 ? p : q;
            v1 = new Vec3(x, y - h, a);
            v2 = new Vec3(x, y - h, b);
            v3 = new Vec3(x, y + h, b);
            v4 = new Vec3(x, y + h, a);
        }
        ElementalGeometry.quad(out, pose, v1, v2, v3, v4, rgb, alpha);
    }
}
