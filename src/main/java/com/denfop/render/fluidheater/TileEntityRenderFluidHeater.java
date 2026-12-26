package com.denfop.render.fluidheater;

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

import com.denfop.blockentity.mechanism.BlockEntityPrimalFluidHeater;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Matrix4f;

public class TileEntityRenderFluidHeater
        implements BlockEntityRenderer<
                BlockEntityPrimalFluidHeater, TileEntityRenderFluidHeater.State> {

    private final BlockEntityRendererProvider.Context contex;

    public TileEntityRenderFluidHeater(BlockEntityRendererProvider.Context p_173636_) {
        this.contex = p_173636_;
    }

    private void prepareRenderState(
            BlockEntityPrimalFluidHeater tile,
            float partialTicks,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int combinedOverlay) {
        if (Minecraft.getInstance().hitResult instanceof BlockHitResult hitResult
                && tile.getBlockPos().equals(hitResult.getBlockPos())) {

            poseStack.pushPose();
            poseStack.translate(0.5, 1.75, 0.5);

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
                    Component.literal(String.format("%d", (int) (tile.getProgress() * 100)) + "%");

            renderFloatingText(text, poseStack, bufferSource, packedLight);
            poseStack.translate(0, -0.25, 0);
            renderFloatingText(text1, poseStack, bufferSource, packedLight);
            poseStack.translate(0, -0.25, 0);
            renderFloatingText(text2, poseStack, bufferSource, packedLight);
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
    public AABB getRenderBoundingBox(BlockEntityPrimalFluidHeater tile) {
        return new AABB(tile.getBlockPos()).expandTowards(0.0, 1.0, 0.0).inflate(1.25, 0.0, 1.25);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntityPrimalFluidHeater tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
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
