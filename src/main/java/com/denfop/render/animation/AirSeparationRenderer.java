package com.denfop.render.animation;

import com.denfop.blockentity.mechanism.generator.things.fluid.BlockEntityAirCollector;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.denfop.render.base.WorldOverlayRenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;

import java.util.WeakHashMap;

public final class AirSeparationRenderer implements BlockEntityRenderer<BlockEntityAirCollector, AirSeparationRenderer.State> {
    private static final int[] GAS = {0x6495ED, 0x49D9DC, 0xD9A05B};
    private static final double TAU = Math.PI * 2;
    private final WeakHashMap<BlockEntityAirCollector, Rotor> rotors = new WeakHashMap<>();

    private static final class Rotor {
        double time = Double.NaN;
        double speed;
        double angle;
    }

    public AirSeparationRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        return 48;
    }

    private static double age(BlockEntityAirCollector tile, int channel, double now) {
        long tick = tile.getAirVisualTick(channel);
        return tick == Long.MIN_VALUE ? Double.POSITIVE_INFINITY : Math.max(0, now - tick);
    }

    public static final class State extends BlockEntityRenderState {
        boolean visible;
        double now;
        Vec3 camera;
        Direction facing;
        double[] ages;
        double rotorAngle, rotorSpeed;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockEntityAirCollector tile, State frame, float partial,
            Vec3 camera, @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, frame, partial, camera, breakProgress);
        frame.visible = tile.getLevel() != null;
        if (!frame.visible) {
            return;
        }
        frame.now = tile.getLevel().getGameTime() + partial;
        frame.camera = camera;
        frame.facing = tile.getFacing();
        frame.ages = new double[4];
        for (int channel = 0; channel < frame.ages.length; channel++) {
            frame.ages[channel] = age(tile, channel, frame.now);
        }
        double since = Math.min(Math.min(frame.ages[0], frame.ages[1]), frame.ages[2]);
        Rotor rotor = rotors.computeIfAbsent(tile, ignored -> new Rotor());
        double dt = Double.isNaN(rotor.time) ? 1 : Math.max(0, Math.min(8, frame.now - rotor.time));
        rotor.time = frame.now;
        double target = since < 23 ? .52 : 0;
        rotor.speed += (target - rotor.speed) * (1 - Math.exp(-dt * .14));
        rotor.angle = (rotor.angle + rotor.speed * dt) % TAU;
        frame.rotorAngle = rotor.angle;
        frame.rotorSpeed = rotor.speed;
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
        if (frame.rotorSpeed < .002) {
            return;
        }
        double distance = camera.distanceToSqr(frame.blockPos.getX() + .5, frame.blockPos.getY() + .5,
                frame.blockPos.getZ() + .5);
        var facing = frame.facing;
        if ((camera.x - frame.blockPos.getX() - .5) * facing.getStepX()
                + (camera.z - frame.blockPos.getZ() - .5) * facing.getStepZ() < .45) {
            return;
        }
        double rotorAngle = frame.rotorAngle;
        double rotorSpeed = frame.rotorSpeed;
        double[] ages = frame.ages;
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
            pose.translate(-.5, -.5, -.5);
            collector.submitCustomGeometry(pose, EnvironmentalMachineParts.FAN, (placement, metal) -> {
                PoseStack fanPose = new PoseStack();
                fanPose.last().set(placement);
                // Replace only the inner rotor visually; original housing and all other faces stay unchanged.
                for (int i = 0; i < 8; i++) {
                    double a = TAU * i / 8 + Math.PI / 8;
                    double b = TAU * (i + 1) / 8 + Math.PI / 8;
                    EnvironmentalMachineParts.fanQuad(metal, fanPose.last(), new double[] {
                            .5, .5, .5 + .31 * Math.cos(a), .5 + .31 * Math.sin(a),
                            .5 + .31 * Math.cos(b), .5 + .31 * Math.sin(b), .5, .5
                    }, .46875f, .34375f, light, overlay);
                }
                fanPose.translate(.5, .5, -.002);
                fanPose.mulPose(Axis.ZP.rotationDegrees((float) Math.toDegrees(rotorAngle)));
                for (int i = 0; i < 3; i++) {
                    double a = i * TAU / 3;
                    double c = Math.cos(a), s = Math.sin(a);
                    double[] blade = {.025, -.027, .235, -.101, .27, .012, .05, .068};
                    for (int j = 0; j < blade.length; j += 2) {
                        double x = blade[j], y = blade[j + 1];
                        blade[j] = x * c - y * s;
                        blade[j + 1] = x * s + y * c;
                    }
                    EnvironmentalMachineParts.fanQuad(metal, fanPose.last(), blade, .34375f, .21875f, light, overlay);
                }
                fanPose.translate(0, 0, -.002);
                EnvironmentalMachineParts.fanQuad(metal, fanPose.last(), new double[]{
                        -.052, -.052, .052, -.052, .052, .052, -.052, .052
                }, .34375f, .21875f, light, overlay);
            });
        } finally {
            pose.popPose();
        }
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
            pose.translate(-.5, -.5, -.5);
            collector.submitCustomGeometry(pose, WorldOverlayRenderTypes.TRANSLUCENT_DEPTH, (placement, out) -> {
                double power = Math.min(1, rotorSpeed / .52);
                for (int i = 0; i < GAS.length; i++) {
                    double age = ages[i];
                    if (age < 18) {
                        double x = .30 + .20 * i;
                        double phase = age / 18;
                        ElementalGeometry.quad(out, placement, new Vec3(x - .04, .16, -.012),
                                new Vec3(x + .04, .16, -.012), new Vec3(x + .04, .20, -.012),
                                new Vec3(x - .04, .20, -.012), GAS[i], (float) (1 - phase));
                    }
                }
                if (distance < 24 * 24) {
                    boolean clean = ages[3] < 20;
                    for (int i = 0; i < 9; i++) {
                        double p = (now * .073 + i / 9.0) % 1;
                        double a = i * TAU / 9 + now * .045;
                        double r = .41 - .27 * p;
                        Vec3 from = new Vec3(.5 + r * Math.cos(a), .5 + r * Math.sin(a), -.65 + .58 * p);
                        Vec3 to = new Vec3(.5 + (r - .035) * Math.cos(a + .14),
                                .5 + (r - .035) * Math.sin(a + .14), from.z + .085);
                        ElementalGeometry.tube(out, placement, from, to, .009, clean && i % 3 == 0 ? 0x94816E : 0x9BDCF0,
                                (float) (.42 * power * Math.sin(Math.PI * p)), 4);
                    }
                }
            });
        } finally {
            pose.popPose();
        }
    }
}
