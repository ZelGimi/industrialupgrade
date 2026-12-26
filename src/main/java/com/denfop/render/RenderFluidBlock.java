package com.denfop.render;

import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.LightLayer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import com.denfop.client.fluid.FluidAppearance;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public class RenderFluidBlock {
    private static final Map<Level, Map<Integer, Map<BlockPos, TickLerp>>> lerpByLevel =
            new WeakHashMap<>();

    private static float getCurrentLerpHeight(TickLerp lerp, long currentTick) {
        float progress = (currentTick - lerp.startTick) / 20f;
        if (progress <= 0.0F) {
            return lerp.startAmount;
        }
        if (progress >= 1.0F) {
            return lerp.targetAmount;
        }
        return lerp.startAmount + (lerp.targetAmount - lerp.startAmount) * progress;
    }

    public static void renderFluid(
            FluidStack fluidStack,
            MultiBufferSource bufferSource,
            Level level,
            BlockPos pos,
            PoseStack poseStack,
            float scale,
            float scale1) {
        renderFluid(fluidStack, bufferSource, level, pos, poseStack, scale, scale1, 0);
    }

    public static void renderFluid(
            FluidStack fluidStack,
            MultiBufferSource bufferSource,
            Level level,
            BlockPos pos,
            PoseStack poseStack,
            float scale,
            float scale1,
            int tank) {
        if (fluidStack.isEmpty()) return;

        FluidAppearance fluidTypeExtensions = FluidAppearance.of(fluidStack.getFluid());

        FluidState state = fluidStack.getFluid().defaultFluidState();
        long gameTime = level == null ? 0L : level.getGameTime();
        float rawHeight = scale;

        Map<BlockPos, TickLerp> lerpMap =
                lerpByLevel
                        .computeIfAbsent(level, k -> new HashMap<>())
                        .computeIfAbsent(tank, k -> new HashMap<>());
        TickLerp lerp = lerpMap.get(pos);
        if (lerp == null) {
            lerp = new TickLerp();
            lerp.startTick = gameTime;
            lerp.startAmount = rawHeight;
            lerp.targetAmount = rawHeight;
            lerpMap.put(pos.immutable(), lerp);
        } else if (lerp.targetAmount != rawHeight) {
            lerp.startAmount = getCurrentLerpHeight(lerp, gameTime);
            lerp.targetAmount = rawHeight;
            lerp.startTick = gameTime;
        }

        scale = (float) (getCurrentLerpHeight(lerp, gameTime));
        TextureAtlasSprite sprite = fluidTypeExtensions.model().flowingMaterial().sprite();
        int tintColor =
                level instanceof net.minecraft.client.renderer.block.BlockAndTintGetter view
                        ? fluidTypeExtensions.tint(state, view, pos)
                        : fluidTypeExtensions.tint(fluidStack);

        poseStack.translate(-0.5, 0, -0.5);
        poseStack.scale(2f * scale1, scale, 2f * scale1);
        MultiBufferSource pBuffer = bufferSource;
        VertexConsumer builder =
                pBuffer.getBuffer(RenderTypes.itemTranslucent(TextureAtlas.LOCATION_BLOCKS));
        int i;
        if (level != null) {
            i =
                    LightCoordsUtil.pack(
                            level.getBrightness(LightLayer.BLOCK, pos),
                            level.getBrightness(LightLayer.SKY, pos));
        } else {
            i = 15728880;
        }
        drawFluidGeometry(builder, poseStack, sprite, i, tintColor);
    }

    public static void renderFluid(
            FluidStack fluidStack,
            MultiBufferSource bufferSource,
            Level level,
            BlockPos pos,
            PoseStack poseStack,
            float scale,
            float scale1,
            float scale2) {
        if (fluidStack.isEmpty()) return;

        FluidAppearance fluidTypeExtensions = FluidAppearance.of(fluidStack.getFluid());

        FluidState state = fluidStack.getFluid().defaultFluidState();

        TextureAtlasSprite sprite = fluidTypeExtensions.model().flowingMaterial().sprite();
        int tintColor =
                level instanceof net.minecraft.client.renderer.block.BlockAndTintGetter view
                        ? fluidTypeExtensions.tint(state, view, pos)
                        : fluidTypeExtensions.tint(fluidStack);

        poseStack.translate(-0.5, 0, -0.5);
        poseStack.scale(2f * scale1, scale, 2f * scale2);
        MultiBufferSource pBuffer = bufferSource;
        VertexConsumer builder =
                pBuffer.getBuffer(RenderTypes.itemTranslucent(TextureAtlas.LOCATION_BLOCKS));
        int i;
        if (level != null) {
            i =
                    LightCoordsUtil.pack(
                            level.getBrightness(LightLayer.BLOCK, pos),
                            level.getBrightness(LightLayer.SKY, pos));
        } else {
            i = 15728880;
        }
        drawFluidGeometry(builder, poseStack, sprite, i, tintColor);
    }

    public record FluidRenderState(
            org.joml.Matrix4f transform, TextureAtlasSprite sprite, int light, int tint) {
        public void submit(
                PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector) {
            pose.pushPose();
            try {
                pose.mulPose(transform);
                collector.submitCustomGeometry(
                        pose,
                        RenderTypes.itemTranslucent(TextureAtlas.LOCATION_BLOCKS),
                        (placement, output) -> {
                            PoseStack local = new PoseStack();
                            local.last().set(placement);
                            drawFluidGeometry(output, local, sprite, light, tint);
                        });
            } finally {
                pose.popPose();
            }
        }
    }

    public static FluidRenderState extractFluid(
            FluidStack fluid,
            Level level,
            BlockPos pos,
            PoseStack pose,
            float height,
            float width) {
        return extractFluid(fluid, level, pos, pose, height, width, 0);
    }

    public static FluidRenderState extractFluid(
            FluidStack fluid,
            Level level,
            BlockPos pos,
            PoseStack pose,
            float height,
            float width,
            int tank) {
        if (fluid.isEmpty()) return null;
        long gameTime = level == null ? 0L : level.getGameTime();
        Map<BlockPos, TickLerp> lerps =
                lerpByLevel
                        .computeIfAbsent(level, k -> new HashMap<>())
                        .computeIfAbsent(tank, k -> new HashMap<>());
        TickLerp lerp = lerps.get(pos);
        if (lerp == null) {
            lerp = new TickLerp();
            lerp.startTick = gameTime;
            lerp.startAmount = height;
            lerp.targetAmount = height;
            lerps.put(pos.immutable(), lerp);
        } else if (lerp.targetAmount != height) {
            lerp.startAmount = getCurrentLerpHeight(lerp, gameTime);
            lerp.targetAmount = height;
            lerp.startTick = gameTime;
        }
        return extractFluid(
                fluid, level, pos, pose, getCurrentLerpHeight(lerp, gameTime), width, width);
    }

    public static FluidRenderState extractFluid(
            FluidStack fluid,
            Level level,
            BlockPos pos,
            PoseStack pose,
            float height,
            float width,
            float depth) {
        if (fluid.isEmpty() || !Float.isFinite(height) || height <= 0.0F) {
            return null;
        }
        FluidAppearance appearance = FluidAppearance.of(fluid.getFluid());
        FluidState fluidState = fluid.getFluid().defaultFluidState();
        TextureAtlasSprite sprite = appearance.model().flowingMaterial().sprite();
        int tint =
                level instanceof net.minecraft.client.renderer.block.BlockAndTintGetter view
                        ? appearance.tint(fluidState, view, pos)
                        : appearance.tint(fluid);
        int light =
                level == null
                        ? 15728880
                        : LightCoordsUtil.pack(
                                level.getBrightness(LightLayer.BLOCK, pos),
                                level.getBrightness(LightLayer.SKY, pos));
        pose.pushPose();
        try {
            pose.translate(-0.5, 0, -0.5);
            pose.scale(2f * width, height, 2f * depth);
            return new FluidRenderState(
                    new org.joml.Matrix4f(pose.last().pose()), sprite, light, tint);
        } finally {
            pose.popPose();
        }
    }

    private static void drawFluidGeometry(
            VertexConsumer builder,
            PoseStack poseStack,
            TextureAtlasSprite sprite,
            int i,
            int tintColor) {
        float height = 1;
        drawQuad(
                builder,
                poseStack,
                0.25f,
                height,
                0.25f,
                0.75f,
                height,
                0.75f,
                sprite.getU0(),
                sprite.getV0(),
                sprite.getU1(),
                sprite.getV1(),
                i,
                tintColor);

        drawQuad(
                builder,
                poseStack,
                0.25f,
                0,
                0.25f,
                0.75f,
                height,
                0.25f,
                sprite.getU0(),
                sprite.getV0(),
                sprite.getU1(),
                sprite.getV1(),
                i,
                tintColor);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180));
        poseStack.translate(-1f, 0, -1.5f);
        drawQuad(
                builder,
                poseStack,
                0.25f,
                0,
                0.75f,
                0.75f,
                height,
                0.75f,
                sprite.getU0(),
                sprite.getV0(),
                sprite.getU1(),
                sprite.getV1(),
                i,
                tintColor);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(90));
        poseStack.translate(-1f, 0, 0);
        drawQuad(
                builder,
                poseStack,
                0.25f,
                0,
                0.25f,
                0.75f,
                height,
                0.25f,
                sprite.getU0(),
                sprite.getV0(),
                sprite.getU1(),
                sprite.getV1(),
                i,
                tintColor);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.mulPose(Axis.YN.rotationDegrees(90));
        poseStack.translate(0, 0, -1f);
        drawQuad(
                builder,
                poseStack,
                0.25f,
                0,
                0.25f,
                0.75f,
                height,
                0.25f,
                sprite.getU0(),
                sprite.getV0(),
                sprite.getU1(),
                sprite.getV1(),
                i,
                tintColor);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(0, 1.01, 1);
        poseStack.mulPose(Axis.XP.rotationDegrees(180));
        drawQuad(
                builder,
                poseStack,
                0.25f,
                height,
                0.25f,
                0.75f,
                height,
                0.75f,
                sprite.getU0(),
                sprite.getV0(),
                sprite.getU1(),
                sprite.getV1(),
                i,
                tintColor);
        poseStack.popPose();
    }

    private static void drawVertex(
            VertexConsumer builder,
            PoseStack poseStack,
            float x,
            float y,
            float z,
            float u,
            float v,
            int packedLight,
            int color,
            float normalY,
            float normalZ) {
        builder.addVertex(poseStack.last().pose(), x, y, z)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(poseStack.last(), 0, normalY, normalZ);
    }

    private static void drawQuad(
            VertexConsumer builder,
            PoseStack poseStack,
            float x0,
            float y0,
            float z0,
            float x1,
            float y1,
            float z1,
            float u0,
            float v0,
            float u1,
            float v1,
            int packedLight,
            int color) {
        boolean horizontal = y0 == y1;
        float normalY = horizontal ? 1.0F : 0.0F;
        float normalZ = horizontal ? 0.0F : -1.0F;
        drawVertex(builder, poseStack, x0, y0, z0, u0, v0, packedLight, color, normalY, normalZ);
        drawVertex(builder, poseStack, x0, y1, z1, u0, v1, packedLight, color, normalY, normalZ);
        drawVertex(builder, poseStack, x1, y1, z1, u1, v1, packedLight, color, normalY, normalZ);
        drawVertex(builder, poseStack, x1, y0, z0, u1, v0, packedLight, color, normalY, normalZ);
    }

    private static class TickLerp {
        long startTick;
        float startAmount;
        float targetAmount;
    }
}
