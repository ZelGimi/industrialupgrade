package com.denfop.render.animation;

import com.denfop.blockentity.mechanism.BlockEntityShield;
import com.denfop.mixin.access.LevelRendererAccessor;
import com.denfop.render.base.WorldOverlayRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

public final class ShieldFieldRenderer {
    private static final Vec3[][] NEAR = mesh(12, 24);
    private static final Vec3[][] FAR = mesh(8, 16);
    private static final Vec3 EMITTER = new Vec3(.5, 1.86, .5);
    private static final Vec3 CENTRE = new Vec3(.5, .5, .5);

    private ShieldFieldRenderer() {}

    public static void render(BlockEntityShield tile, RenderLevelStageEvent event) {
        if (tile.getLevel() == null
                || tile.isRemoved()
                || tile.getLevel() != Minecraft.getInstance().level) return;
        Vec3 origin = Vec3.atLowerCornerOf(tile.getBlockPos());
        double distance = event.getLevelRenderState().cameraRenderState.pos.distanceToSqr(origin);
        if (distance > 96 * 96) return;
        float partial =
                Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double now = tile.getLevel().getGameTime() + partial;
        double age = now - tile.getShieldVisualTime();
        if (age < 0 || age > 22) return;
        boolean near = distance < 32 * 32;
        int[] ids = tile.getShieldVisualTargets();
        boolean attack = age < 7 && ids.length > 0;
        float attackStrength = attack ? (float) (1 - age / 7) : 0;
        int color = attack ? 0xFF5945 : 0x36C9F3;
        double t = (now + (tile.getBlockPos().asLong() & 127)) % 2400;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        try {
            pose.translate(origin.x, origin.y, origin.z);
            VertexConsumer out =
                    ((LevelRendererAccessor) event.getLevelRenderer())
                            .getRenderBuffers()
                            .bufferSource()
                            .getBuffer(WorldOverlayRenderTypes.TRANSLUCENT_DEPTH);
            if (!tile.isShieldVisualPowered()) {
                if (tile.visibleShield)
                    ElementalGeometry.ring(
                            out,
                            pose.last(),
                            8,
                            .5,
                            0,
                            Math.PI * 2,
                            near ? 32 : 16,
                            .012,
                            0x36C9F3,
                            .13f);
                return;
            }

            for (int i = 0; i < 2; i++) {
                double h = 1.05 + .52 * ((t * .048 + i * .5) % 1);
                ElementalGeometry.ring(
                        out,
                        pose.last(),
                        .23,
                        h,
                        (i == 0 ? 1 : -1) * t * .11,
                        Math.PI * 1.35,
                        near ? 16 : 8,
                        .018,
                        color,
                        .5f);
            }
            ElementalGeometry.spark(
                    out, pose.last(), EMITTER, .075 + .055 * attackStrength, color, .65f);
            if (tile.visibleShield) {
                shell(out, pose.last(), near ? NEAR : FAR, t, color, attackStrength);
                double latitude = Math.sin(t * .026) * 1.32;
                double r = 8 * Math.cos(latitude), y = .5 + 8 * Math.sin(latitude);
                ElementalGeometry.ring(
                        out,
                        pose.last(),
                        r,
                        y,
                        t * .025,
                        Math.PI * 2,
                        near ? 36 : 18,
                        .023,
                        color,
                        .47f);
                ElementalGeometry.ring(
                        out,
                        pose.last(),
                        8,
                        .5,
                        t * .045,
                        Math.PI * .78,
                        near ? 18 : 9,
                        .042,
                        color,
                        .62f);
                if (attackStrength > 0) {
                    double wave = 8 * (.85 + .15 * (1 - attackStrength));
                    ElementalGeometry.ring(
                            out,
                            pose.last(),
                            wave,
                            .5,
                            0,
                            Math.PI * 2,
                            near ? 28 : 14,
                            .04,
                            0xFFB057,
                            .6f * attackStrength);
                }
            }
            if (tile.visibleLaser && attack) {
                for (int id : ids) {
                    Entity entity = tile.getLevel().getEntity(id);
                    if (entity == null || !entity.isAlive()) continue;
                    Vec3 end =
                            entity.getPosition(partial)
                                    .add(0, entity.getBbHeight() * .55, 0)
                                    .subtract(origin);
                    if (end.distanceToSqr(CENTRE) > 16 * 16) continue;
                    beam(out, pose.last(), end, t, attackStrength, id, near);
                }
            }
        } finally {
            pose.popPose();
        }
    }

    private static Vec3[][] mesh(int lat, int lng) {
        Vec3[][] points = new Vec3[lat + 1][lng + 1];
        for (int i = 0; i <= lat; i++) {
            double a = -Math.PI / 2 + Math.PI * i / lat;
            for (int j = 0; j <= lng; j++) {
                double b = 2 * Math.PI * j / lng;
                points[i][j] =
                        new Vec3(
                                .5 + 8 * Math.cos(a) * Math.cos(b),
                                .5 + 8 * Math.sin(a),
                                .5 + 8 * Math.cos(a) * Math.sin(b));
            }
        }
        return points;
    }

    private static void shell(
            VertexConsumer out,
            PoseStack.Pose pose,
            Vec3[][] grid,
            double t,
            int color,
            float hit) {
        int lat = grid.length - 1, lng = grid[0].length - 1;
        double sweep = (.5 + .5 * Math.sin(t * .035)) * lat;
        for (int i = 0; i < lat; i++)
            for (int j = 0; j < lng; j++) {
                double band = Math.max(0, 1 - Math.abs(i + .5 - sweep) / 2);
                float alpha = (float) (.025 + .048 * band + .035 * hit);
                ElementalGeometry.quad(
                        out,
                        pose,
                        grid[i][j],
                        grid[i][j + 1],
                        grid[i + 1][j + 1],
                        grid[i + 1][j],
                        color,
                        alpha);
                if (i % 3 == 0 && j % 2 == 0) {
                    ElementalGeometry.tube(
                            out, pose, grid[i][j], grid[i][j + 1], .009, color, .12f, 4);
                    ElementalGeometry.tube(
                            out, pose, grid[i][j], grid[i + 1][j], .009, color, .12f, 4);
                }
            }
    }

    private static void beam(
            VertexConsumer out,
            PoseStack.Pose pose,
            Vec3 end,
            double time,
            float power,
            int id,
            boolean near) {
        float intensity = .40f + .55f * power;
        ElementalGeometry.tube(out, pose, EMITTER, end, .060, 0xFF392C, .20f * intensity, 6);
        ElementalGeometry.tube(out, pose, EMITTER, end, .026, 0xFF7150, .76f * intensity, 6);
        ElementalGeometry.tube(out, pose, EMITTER, end, .010, 0xFFF0C8, .92f * intensity, 4);
        Vec3 delta = end.subtract(EMITTER);
        for (int j = 0; j < (near ? 3 : 1); j++) {
            double u = (time * .16 + j / 3.0 + (id & 15) * .07) % 1;
            Vec3 a = EMITTER.add(delta.scale(u)),
                    b = EMITTER.add(delta.scale(Math.min(1, u + .085)));
            ElementalGeometry.tube(out, pose, a, b, .047, 0xFFE8A5, .8f * intensity, 6);
        }
        if (near)
            ElementalGeometry.spark(
                    out, pose, end, .11 + .05 * Math.sin(time * .45 + id), 0xFFBD54, intensity);
    }
}
