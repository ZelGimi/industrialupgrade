package com.denfop.render;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.FormattedCharSequence;

import com.denfop.blockentity.mechanism.BlockEntityPrimalGasChamber;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Matrix4f;

public class TileEntityRenderGasChamber
        implements BlockEntityRenderer<
                BlockEntityPrimalGasChamber, TileEntityRenderGasChamber.State> {
    private final BlockEntityRendererProvider.Context contex;

    public TileEntityRenderGasChamber(BlockEntityRendererProvider.Context p_173636_) {
        this.contex = p_173636_;
    }

    private void prepareRenderState(
            BlockEntityPrimalGasChamber tile,
            float partialTicks,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int combinedOverlay) {
        renderTanks(tile, poseStack, bufferSource, packedLight, combinedOverlay);
        if (Minecraft.getInstance().hitResult instanceof BlockHitResult hitResult
                && tile.getBlockPos().equals(hitResult.getBlockPos())) {

            poseStack.pushPose();
            poseStack.translate(0.5, 3.25, 0.5);

            Component text =
                    (tile.fluidTank1.isEmpty())
                            ? Component.translatable("iu.render.tank.empty", 1)
                            : Component.literal(
                                    com.denfop.utils.ModUtils.cleanComponentString(
                                                    tile.fluidTank1
                                                            .getFluid()
                                                            .getHoverName()
                                                            .getString())
                                            + ": "
                                            + tile.fluidTank1.getFluidAmount()
                                            + "/"
                                            + tile.fluidTank1.getCapacity());

            Component text1 =
                    (tile.fluidTank2.isEmpty())
                            ? Component.translatable("iu.render.tank.empty", 2)
                            : Component.literal(
                                    com.denfop.utils.ModUtils.cleanComponentString(
                                                    tile.fluidTank2
                                                            .getFluid()
                                                            .getHoverName()
                                                            .getString())
                                            + ": "
                                            + tile.fluidTank2.getFluidAmount()
                                            + "/"
                                            + tile.fluidTank2.getCapacity());
            Component text2 =
                    (tile.fluidTank3.isEmpty())
                            ? Component.translatable("iu.render.tank.empty", 3)
                            : Component.literal(
                                    com.denfop.utils.ModUtils.cleanComponentString(
                                                    tile.fluidTank3
                                                            .getFluid()
                                                            .getHoverName()
                                                            .getString())
                                            + ": "
                                            + tile.fluidTank3.getFluidAmount()
                                            + "/"
                                            + tile.fluidTank3.getCapacity());

            Component text3 =
                    Component.literal(String.format("%d", (int) (tile.getProgress() * 100)) + "%");

            renderFloatingText(text, poseStack, bufferSource, packedLight);
            poseStack.translate(0, -0.25, 0);
            renderFloatingText(text1, poseStack, bufferSource, packedLight);
            poseStack.translate(0, -0.25, 0);
            renderFloatingText(text2, poseStack, bufferSource, packedLight);
            poseStack.translate(0, -0.25, 0);
            renderFloatingText(text3, poseStack, bufferSource, packedLight);
            poseStack.popPose();
        }
    }

    private void renderTanks(
            BlockEntityPrimalGasChamber tile,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int combinedOverlay) {
        if (!tile.fluidTank1.getFluid().isEmpty()
                && tile.fluidTank1.getFluid().getFluid() != null
                        & tile.fluidTank1.getFluid().getFluid() != Fluids.EMPTY) {
            poseStack.pushPose();
            poseStack.translate(0.175, 0, 0.175);
            if (tile.facing == 2 || tile.facing == 3) {
                poseStack.translate(0.67 + 0.125, +1, 0.022 - 0.125);
            } else {
                poseStack.translate(0.022 - 0.125, +1, 0.67 + 0.125);
            }
            float scale = tile.fluidTank1.getFluidAmount() * 1F / tile.fluidTank1.getCapacity();
            scale *= 0.94f;
            if (tile.facing == 2 || tile.facing == 3) {
                bufferSource.fluids.add(
                        RenderFluidBlock.extractFluid(
                                tile.fluidTank1.getFluid(),
                                tile.getLevel(),
                                tile.getPos(),
                                poseStack,
                                scale,
                                0.38f,
                                0.95f));
            } else {
                bufferSource.fluids.add(
                        RenderFluidBlock.extractFluid(
                                tile.fluidTank1.getFluid(),
                                tile.getLevel(),
                                tile.getPos(),
                                poseStack,
                                scale,
                                0.95f,
                                0.38f));
            }
            poseStack.popPose();
        }
        if (!tile.fluidTank2.getFluid().isEmpty()
                && tile.fluidTank2.getFluid().getFluid() != null
                        & tile.fluidTank2.getFluid().getFluid() != Fluids.EMPTY) {
            poseStack.pushPose();
            poseStack.translate(0.175, 0, 0.175);
            if (tile.facing == 2 || tile.facing == 3) {
                poseStack.translate(0 + 0.125, +1, 0.022 - 0.125);
            } else {
                poseStack.translate(0.022 - 0.125, +1, 0 + 0.125);
            }
            float scale = tile.fluidTank2.getFluidAmount() * 1F / tile.fluidTank2.getCapacity();
            scale *= 0.94f;
            if (tile.facing == 2 || tile.facing == 3) {
                bufferSource.fluids.add(
                        RenderFluidBlock.extractFluid(
                                tile.fluidTank2.getFluid(),
                                tile.getLevel(),
                                tile.getPos(),
                                poseStack,
                                scale,
                                0.38f,
                                0.95f));
            } else {
                bufferSource.fluids.add(
                        RenderFluidBlock.extractFluid(
                                tile.fluidTank2.getFluid(),
                                tile.getLevel(),
                                tile.getPos(),
                                poseStack,
                                scale,
                                0.95f,
                                0.38f));
            }
            poseStack.popPose();
        }
        if (!tile.fluidTank3.getFluid().isEmpty()
                && tile.fluidTank3.getFluid().getFluid() != null
                        & tile.fluidTank3.getFluid().getFluid() != Fluids.EMPTY) {
            poseStack.pushPose();
            poseStack.translate(0.0251, 0, 0.0251);

            float scale = tile.fluidTank3.getFluidAmount() * 1F / tile.fluidTank3.getCapacity();
            scale *= 0.94f;
            if (tile.facing == 2 || tile.facing == 3) {
                bufferSource.fluids.add(
                        RenderFluidBlock.extractFluid(
                                tile.fluidTank3.getFluid(),
                                tile.getLevel(),
                                tile.getPos(),
                                poseStack,
                                scale,
                                0.95f,
                                0.95f));
            } else {
                bufferSource.fluids.add(
                        RenderFluidBlock.extractFluid(
                                tile.fluidTank3.getFluid(),
                                tile.getLevel(),
                                tile.getPos(),
                                poseStack,
                                scale,
                                0.95f,
                                0.95f));
            }
            poseStack.popPose();
        }
    }

    private void renderFloatingText(
            Component text, PoseStack poseStack, State buffer, int packedLight) {
        boolean flag = true;
        int i = 0;
        poseStack.pushPose();
        poseStack.translate(0, 0, 0);
        poseStack.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        poseStack.scale(0.025F, -0.025F, 0.025F);
        var matrix4f = poseStack.last().pose();
        float f = Minecraft.getInstance().options.getBackgroundOpacity(0.25F);
        int j = (int) (f * 255.0F) << 24;
        Font font = Minecraft.getInstance().font;
        float f1 = (float) (-font.width(text) / 2);
        buffer.text(
                text,
                f1,
                i,
                553648127,
                false,
                poseStack,
                Font.DisplayMode.SEE_THROUGH,
                j,
                packedLight);
        if (flag) {
            buffer.text(text, f1, i, -1, false, poseStack, Font.DisplayMode.NORMAL, 0, packedLight);
        }

        poseStack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityPrimalGasChamber tile) {
        return new AABB(tile.getBlockPos()).expandTowards(0.0, 1.0, 0.0).inflate(1.25, 0.0, 1.25);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntityPrimalGasChamber tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        state.fluids.clear();
        state.texts.clear();
        prepareRenderState(
                tile,
                partialTicks,
                new PoseStack(),
                state,
                state.lightCoords,
                OverlayTexture.NO_OVERLAY);
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (var fluid : state.fluids) if (fluid != null) fluid.submit(pose, collector);
        for (var text : state.texts) {
            pose.pushPose();
            try {
                pose.mulPose(text.transform());
                collector.submitText(
                        pose,
                        text.x(),
                        text.y(),
                        text.text(),
                        text.shadow(),
                        text.mode(),
                        text.light(),
                        text.color(),
                        text.background(),
                        0);
            } finally {
                pose.popPose();
            }
        }
    }

    public static final class State extends BlockEntityRenderState {
        private final List<RenderFluidBlock.FluidRenderState> fluids = new ArrayList<>();
        private final List<TextPlacement> texts = new ArrayList<>();

        private void text(
                Component text,
                float x,
                float y,
                int color,
                boolean shadow,
                PoseStack pose,
                Font.DisplayMode mode,
                int background,
                int light) {
            texts.add(
                    new TextPlacement(
                            text.getVisualOrderText(),
                            new Matrix4f(pose.last().pose()),
                            x,
                            y,
                            color,
                            shadow,
                            mode,
                            background,
                            light));
        }
    }

    private record TextPlacement(
            FormattedCharSequence text,
            Matrix4f transform,
            float x,
            float y,
            int color,
            boolean shadow,
            Font.DisplayMode mode,
            int background,
            int light) {}
}
