package com.denfop.render.animation;

import com.denfop.blockentity.mechanism.BlockEntityPalletGenerator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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

import java.util.WeakHashMap;

public final class RadioisotopeGeneratorRenderer implements BlockEntityRenderer<BlockEntityPalletGenerator, RadioisotopeGeneratorRenderer.State> {
    private static final int GREEN = 0x83F64F;
    private static final int CORE = 0xC9FF9A;
    private final WeakHashMap<BlockEntityPalletGenerator, Glow> glowCache = new WeakHashMap<>();

    private static final class Glow {
        double time = Double.NaN;
        double intensity;
    }

    public RadioisotopeGeneratorRenderer(BlockEntityRendererProvider.Context context) {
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
        double strength;
        int installed;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockEntityPalletGenerator tile, State frame, float partial,
            Vec3 camera, @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, frame, partial, camera, breakProgress);
        frame.visible = tile.getLevel() != null;
        if (!frame.visible) {
            return;
        }
        frame.now = tile.getLevel().getGameTime() + partial;
        frame.camera = camera;
        frame.facing = tile.getFacing();
        int packed = tile.getRtgVisualState();
        boolean fresh = tile.getRtgVisualTick() != Long.MIN_VALUE && frame.now - tile.getRtgVisualTick() < 60;
        double target = fresh ? Math.min(100, packed & 255) / 100.0 : 0;
        Glow glow = glowCache.computeIfAbsent(tile, ignored -> new Glow());
        double dt = Double.isNaN(glow.time) ? 1 : Math.max(0, Math.min(10, frame.now - glow.time));
        glow.time = frame.now;
        glow.intensity += (target - glow.intensity) * (1 - Math.exp(-dt * .20));
        frame.strength = glow.intensity;
        frame.installed = fresh ? packed >>> 8 & 63 : 0;
    }

    @Override
    public void submit(State frame, PoseStack pose, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (!frame.visible) {
            return;
        }
        Vec3 camera = frame.camera;

        double now = frame.now;
        double strength = frame.strength;
        int installed = frame.installed;
        if (strength < .005 && installed == 0) {
            return;
        }
        double distance = camera.distanceToSqr(frame.blockPos.getX() + .5, frame.blockPos.getY() + .5,
                frame.blockPos.getZ() + .5);
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            pose.mulPose(Axis.YP.rotationDegrees(-frame.facing.toYRot()));
            pose.translate(-.5, -.5, -.5);
            collector.submitCustomGeometry(pose, WorldOverlayRenderTypes.TRANSLUCENT_DEPTH, (placement, out) -> {
                if (strength >= .005) {
                    for (int i = 0; i < 3; i++) {
                        double x = (5 + i * 3) / 16.0;
                        double wave = (now * (.025 + .018 * strength) + i / 3.0) % 1;
                        double z = .28 + .44 * wave;
                        float alpha = (float) (strength * (.35 + .55 * Math.sin(Math.PI * wave)));
                        top(out, placement, x - .024, z - .068, x + .024, z + .068, CORE, alpha);
                        top(out, placement, x - .030, .25, x + .030, .75, GREEN, (float) (.18 * strength));
                    }
                    double sweep = .25 + .5 * ((now * (.025 + .018 * strength)) % 1);
                    front(out, placement, sweep - .035, .70, sweep + .035, .78, CORE, (float) (.8 * strength));
                    if (distance < 16 * 16) {
                        for (int i = 0; i < 3; i++) {
                            double phase = (now * .032 + i / 3.0) % 1;
                            double x = .30 + i * .20 + .017 * Math.sin(now * .11 + i);
                            double y = 1.02 + phase * .22;
                            double z = .48 + .04 * Math.sin(phase * 6.28 + i);
                            ElementalGeometry.spark(out, placement, new Vec3(x, y, z), .014,
                                    GREEN, (float) (.24 * strength * (1 - phase)));
                        }
                    }
                }
                for (int i = 0; i < 6; i++) {
                    if ((installed & 1 << i) == 0) {
                        continue;
                    }
                    double x = .22 + i * .112;
                    float alpha = (float) (.34 + strength * (.35 + .25 * Math.sin(now * .12 - i * .65)));
                    front(out, placement, x - .019, .105, x + .019, .143, GREEN, alpha);
                }
            });
        } finally {
            pose.popPose();
        }
    }

    private static void top(VertexConsumer out, PoseStack.Pose pose, double x1, double z1, double x2, double z2,
            int color, float alpha) {
        ElementalGeometry.quad(out, pose, new Vec3(x1, 1.002, z1), new Vec3(x2, 1.002, z1),
                new Vec3(x2, 1.002, z2), new Vec3(x1, 1.002, z2), color, alpha);
    }

    private static void front(VertexConsumer out, PoseStack.Pose pose, double x1, double y1, double x2, double y2,
            int color, float alpha) {
        ElementalGeometry.quad(out, pose, new Vec3(x1, y1, 1.002), new Vec3(x2, y1, 1.002),
                new Vec3(x2, y2, 1.002), new Vec3(x1, y2, 1.002), color, alpha);
    }
}
