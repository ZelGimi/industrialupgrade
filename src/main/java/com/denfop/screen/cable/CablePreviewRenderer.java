package com.denfop.screen.cable;

import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.EnumMap;
import java.util.EnumSet;

public class CablePreviewRenderer {

    private static final float MODEL_Z = 220.0F;
    private static final int CENTER_Y_OFFSET = 6;

    public void render(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                       CablePreviewStateFactory.PreparedPreview preview, EnumSet<Direction> blacklist,
                       CablePreviewHitResult hovered, EnumMap<Direction, BlockState> neighbors,
                       float yaw, float pitch, float zoom) {
        if (preview != null) {
            CablePreviewPictureInPicture.submit(graphics, x, y, width, height, preview, blacklist, hovered,
                    neighbors, yaw, pitch, zoom, true);
        }
    }

    public void renderWithoutOutline(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                     CablePreviewStateFactory.PreparedPreview preview, EnumSet<Direction> blacklist,
                                     CablePreviewHitResult hovered, EnumMap<Direction, BlockState> neighbors,
                                     float yaw, float pitch, float zoom) {
        if (preview != null) {
            CablePreviewPictureInPicture.submit(graphics, x, y, width, height, preview, blacklist, hovered,
                    neighbors, yaw, pitch, zoom, false);
        }
    }

    public CablePreviewHitResult pick(int mouseX,
                                      int mouseY,
                                      int x,
                                      int y,
                                      int width,
                                      int height,
                                      CablePreviewStateFactory.PreparedPreview preview,
                                      float yaw,
                                      float pitch,
                                      float zoom) {
        if (preview == null) {
            return null;
        }

        if (mouseX < x || mouseX >= x + width || mouseY < y || mouseY >= y + height) {
            return null;
        }

        Matrix4f modelToScreen = cameraTransform(x, y, width, height, MODEL_Z, yaw, pitch, zoom);
        Matrix4f inverse = new Matrix4f(modelToScreen).invert();

        Vector4f near = new Vector4f(mouseX, mouseY, -1000.0F, 1.0F).mul(inverse);
        Vector4f far = new Vector4f(mouseX, mouseY, 1000.0F, 1.0F).mul(inverse);

        Vec3 origin = new Vec3(near.x() / near.w(), near.y() / near.w(), near.z() / near.w());
        Vec3 target = new Vec3(far.x() / far.w(), far.y() / far.w(), far.z() / far.w());
        Vec3 direction = target.subtract(origin).normalize();

        CablePreviewPart bestPart = null;
        AABB bestBox = null;
        double bestDepth = Double.POSITIVE_INFINITY;

        for (CablePreviewPart part : CablePreviewPart.values()) {
            for (AABB box : preview.boxes(part)) {
                double hit = intersectRay(origin, direction, box);
                if (hit < bestDepth) {
                    bestDepth = hit;
                    bestPart = part;
                    bestBox = box;
                } else if (bestPart == CablePreviewPart.CENTER && part != CablePreviewPart.CENTER && Math.abs(hit - bestDepth) < 0.0001D) {
                    bestDepth = hit;
                    bestPart = part;
                    bestBox = box;
                }
            }
        }

        if (bestPart == null || bestBox == null || Double.isInfinite(bestDepth)) {
            return null;
        }

        return new CablePreviewHitResult(bestPart, bestBox, preview.mergedBox(bestPart).getCenter(), bestDepth);
    }

    public ScreenProjection projectPoint(Vec3 point,
                                         int x,
                                         int y,
                                         int width,
                                         int height,
                                         float yaw,
                                         float pitch,
                                         float zoom) {
        Matrix4f matrix = cameraTransform(x, y, width, height, MODEL_Z, yaw, pitch, zoom);
        Vector4f vec = new Vector4f((float) point.x, (float) point.y, (float) point.z, 1.0F).mul(matrix);
        return new ScreenProjection(vec.x(), vec.y(), vec.z());
    }

    static Matrix4f cameraTransform(int x, int y, int width, int height, float depth,
                                    float yaw, float pitch, float zoom) {
        int centerX = x + (width / 2);
        int centerY = y + (height / 2) + CENTER_Y_OFFSET;
        float scale = computeScale(width, height, zoom);

        return new Matrix4f()
                .translation(centerX, centerY, depth)
                .scale(scale, -scale, scale)
                .rotate(Axis.XP.rotationDegrees(pitch))
                .rotate(Axis.YP.rotationDegrees(yaw))
                .translate(-0.5F, -0.5F, -0.5F);
    }

    private static float computeScale(int width, int height, float zoom) {
        float base = Math.min(width, height) * 0.37F;
        return Mth.clamp(base * zoom, 30.0F, 86.0F);
    }

    private double intersectRay(Vec3 origin, Vec3 direction, AABB box) {
        double tMin = 0.0D;
        double tMax = Double.POSITIVE_INFINITY;

        tMin = intersectAxis(origin.x, direction.x, box.minX, box.maxX, tMin, true);
        tMax = intersectAxis(origin.x, direction.x, box.minX, box.maxX, tMax, false);
        if (tMax < tMin) return Double.POSITIVE_INFINITY;

        tMin = intersectAxis(origin.y, direction.y, box.minY, box.maxY, tMin, true);
        tMax = intersectAxis(origin.y, direction.y, box.minY, box.maxY, tMax, false);
        if (tMax < tMin) return Double.POSITIVE_INFINITY;

        tMin = intersectAxis(origin.z, direction.z, box.minZ, box.maxZ, tMin, true);
        tMax = intersectAxis(origin.z, direction.z, box.minZ, box.maxZ, tMax, false);
        if (tMax < tMin) return Double.POSITIVE_INFINITY;

        return tMin;
    }

    private double intersectAxis(double origin,
                                 double direction,
                                 double min,
                                 double max,
                                 double current,
                                 boolean lowerBound) {
        if (Math.abs(direction) < 1.0E-7D) {
            if (origin < min || origin > max) {
                return lowerBound ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY;
            }
            return current;
        }

        double inv = 1.0D / direction;
        double t1 = (min - origin) * inv;
        double t2 = (max - origin) * inv;

        double enter = Math.min(t1, t2);
        double exit = Math.max(t1, t2);

        return lowerBound ? Math.max(current, enter) : Math.min(current, exit);
    }


    public record ScreenProjection(float x, float y, float z) {
    }
}