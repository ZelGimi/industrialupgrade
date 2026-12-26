package com.denfop.render.animation;

import com.denfop.blockentity.mechanism.generator.things.fluid.BlockEntityAirCollector;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;

import java.util.WeakHashMap;

public final class AirSeparationRenderer implements BlockEntityRenderer<BlockEntityAirCollector> {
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

    @Override
    public void render(BlockEntityAirCollector tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (tile.getLevel() == null) {
            return;
        }
        double now = tile.getLevel().getGameTime() + partial;
        double since = Math.min(Math.min(age(tile, 0, now), age(tile, 1, now)), age(tile, 2, now));
        Rotor rotor = rotors.computeIfAbsent(tile, ignored -> new Rotor());
        double dt = Double.isNaN(rotor.time) ? 1 : Math.max(0, Math.min(8, now - rotor.time));
        rotor.time = now;
        double target = since < 23 ? .52 : 0;
        rotor.speed += (target - rotor.speed) * (1 - Math.exp(-dt * .14));
        rotor.angle = (rotor.angle + rotor.speed * dt) % TAU;
        if (rotor.speed < .002 && target == 0) {
            return;
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double distance = camera.distanceToSqr(tile.getBlockPos().getX() + .5, tile.getBlockPos().getY() + .5,
                tile.getBlockPos().getZ() + .5);
        var facing = tile.getFacing();
        if ((camera.x - tile.getBlockPos().getX() - .5) * facing.getStepX()
                + (camera.z - tile.getBlockPos().getZ() - .5) * facing.getStepZ() < .45) {
            return;
        }
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            pose.mulPose(Vector3f.YP.rotationDegrees(180 - facing.toYRot()));
            pose.translate(-.5, -.5, -.5);
            VertexConsumer metal = buffers.getBuffer(EnvironmentalMachineParts.FAN);
            // Replace only the inner rotor visually; original housing and all other faces stay unchanged.
            for (int i = 0; i < 8; i++) {
                double a = TAU * i / 8 + Math.PI / 8;
                double b = TAU * (i + 1) / 8 + Math.PI / 8;
                EnvironmentalMachineParts.fanQuad(metal, pose, new double[] {
                        .5, .5, .5 + .31 * Math.cos(a), .5 + .31 * Math.sin(a),
                        .5 + .31 * Math.cos(b), .5 + .31 * Math.sin(b), .5, .5
                }, .46875f, .34375f, light, overlay);
            }
            pose.translate(.5, .5, -.002);
            pose.mulPose(Vector3f.ZP.rotationDegrees((float) Math.toDegrees(rotor.angle)));
            for (int i = 0; i < 3; i++) {
                double a = i * TAU / 3;
                double c = Math.cos(a), s = Math.sin(a);
                double[] blade = {.025, -.027, .235, -.101, .27, .012, .05, .068};
                for (int j = 0; j < blade.length; j += 2) {
                    double x = blade[j], y = blade[j + 1];
                    blade[j] = x * c - y * s;
                    blade[j + 1] = x * s + y * c;
                }
                EnvironmentalMachineParts.fanQuad(metal, pose, blade, .34375f, .21875f, light, overlay);
            }
            pose.translate(0, 0, -.002);
            EnvironmentalMachineParts.fanQuad(metal, pose, new double[]{
                    -.052, -.052, .052, -.052, .052, .052, -.052, .052
            }, .34375f, .21875f, light, overlay);
        } finally {
            pose.popPose();
        }
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            pose.mulPose(Vector3f.YP.rotationDegrees(180 - facing.toYRot()));
            pose.translate(-.5, -.5, -.5);
            VertexConsumer out = buffers.getBuffer(ElementalGeometry.AURA);
            double power = Math.min(1, rotor.speed / .52);
            for (int i = 0; i < GAS.length; i++) {
                double age = age(tile, i, now);
                if (age < 18) {
                    double x = .30 + .20 * i;
                    double phase = age / 18;
                    ElementalGeometry.quad(out, pose, new Vec3(x - .04, .16, -.012),
                            new Vec3(x + .04, .16, -.012), new Vec3(x + .04, .20, -.012),
                            new Vec3(x - .04, .20, -.012), GAS[i], (float) (1 - phase));
                }
            }
            if (distance < 24 * 24) {
                boolean clean = age(tile, 3, now) < 20;
                for (int i = 0; i < 9; i++) {
                    double p = (now * .073 + i / 9.0) % 1;
                    double a = i * TAU / 9 + now * .045;
                    double r = .41 - .27 * p;
                    Vec3 from = new Vec3(.5 + r * Math.cos(a), .5 + r * Math.sin(a), -.65 + .58 * p);
                    Vec3 to = new Vec3(.5 + (r - .035) * Math.cos(a + .14),
                            .5 + (r - .035) * Math.sin(a + .14), from.z + .085);
                    ElementalGeometry.tube(out, pose, from, to, .009, clean && i % 3 == 0 ? 0x94816E : 0x9BDCF0,
                            (float) (.42 * power * Math.sin(Math.PI * p)), 4);
                }
            }
        } finally {
            pose.popPose();
        }
    }
}
