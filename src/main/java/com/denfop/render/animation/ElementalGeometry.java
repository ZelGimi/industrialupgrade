package com.denfop.render.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;

public final class ElementalGeometry {
    private ElementalGeometry() {}

    public static void vertex(
            VertexConsumer out, PoseStack.Pose pose, Vec3 p, int rgb, float alpha) {
        out.addVertex(pose.pose(), (float) p.x, (float) p.y, (float) p.z)
                .setColor(
                        (rgb >> 16 & 255) / 255f,
                        (rgb >> 8 & 255) / 255f,
                        (rgb & 255) / 255f,
                        alpha);
    }

    public static void quad(
            VertexConsumer out,
            PoseStack.Pose pose,
            Vec3 a,
            Vec3 b,
            Vec3 c,
            Vec3 d,
            int color,
            float alpha) {
        if (alpha <= .004f) return;
        vertex(out, pose, a, color, alpha);
        vertex(out, pose, b, color, alpha);
        vertex(out, pose, c, color, alpha);
        vertex(out, pose, d, color, alpha);
    }

    public static void tube(
            VertexConsumer out,
            PoseStack.Pose pose,
            Vec3 start,
            Vec3 end,
            double width,
            int color,
            float alpha,
            int sides) {
        Vec3 dir = end.subtract(start);
        if (dir.lengthSqr() < 1e-9 || alpha <= .004f) return;
        dir = dir.normalize();
        Vec3 u =
                dir.cross(Math.abs(dir.y) > .9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 v = dir.cross(u);
        for (int i = 0; i < sides; i++) {
            double a = i * 2 * Math.PI / sides, b = (i + 1) * 2 * Math.PI / sides;
            Vec3 x = u.scale(Math.cos(a) * width).add(v.scale(Math.sin(a) * width));
            Vec3 y = u.scale(Math.cos(b) * width).add(v.scale(Math.sin(b) * width));
            quad(out, pose, start.add(x), start.add(y), end.add(y), end.add(x), color, alpha);
        }
    }

    public static Vec3 polar(double radius, double y, double angle) {
        return new Vec3(.5 + radius * Math.cos(angle), y, .5 + radius * Math.sin(angle));
    }

    public static void ring(
            VertexConsumer out,
            PoseStack.Pose pose,
            double radius,
            double y,
            double offset,
            double span,
            int count,
            double width,
            int color,
            float alpha) {
        Vec3 prev = polar(radius, y, offset);
        for (int i = 1; i <= count; i++) {
            Vec3 next = polar(radius, y, offset + span * i / count);
            tube(out, pose, prev, next, width, color, alpha, 4);
            prev = next;
        }
    }

    public static void spark(
            VertexConsumer out,
            PoseStack.Pose pose,
            Vec3 point,
            double size,
            int color,
            float alpha) {
        tube(out, pose, point.add(0, -size, 0), point.add(0, size, 0), size * .18, color, alpha, 4);
        tube(out, pose, point.add(-size, 0, 0), point.add(size, 0, 0), size * .18, color, alpha, 4);
        tube(out, pose, point.add(0, 0, -size), point.add(0, 0, size), size * .18, color, alpha, 4);
    }
}
