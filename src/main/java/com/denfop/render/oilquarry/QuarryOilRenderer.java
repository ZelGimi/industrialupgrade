package com.denfop.render.oilquarry;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.util.FormattedCharSequence;

import com.denfop.IUItem;
import com.denfop.api.vein.common.Type;
import com.denfop.blockentity.base.BlockEntityQuarryVein;
import com.denfop.blocks.FluidName;
import com.denfop.utils.Localization;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

public class QuarryOilRenderer
        implements BlockEntityRenderer<BlockEntityQuarryVein, QuarryOilRenderer.State> {

    private final BlockEntityRendererProvider.Context contex;

    public QuarryOilRenderer(BlockEntityRendererProvider.Context context) {
        this.contex = context;
    }

    private void prepareRenderState(
            BlockEntityQuarryVein tile,
            float partialTicks,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int packedOverlay) {

        if (tile.vein == null || !tile.vein.get()) return;
        float rotation = (float) ((tile.getLevel().getGameTime() % 720 + partialTicks) * .5);

        if (tile.vein.getType() != Type.EMPTY) {
            poseStack.pushPose();
            poseStack.translate(0.5D, 1.35D, 0.5D);
            poseStack.scale(0.25f, 0.25f, 0.25f);
            poseStack.mulPose(Axis.XP.rotationDegrees(rotation));
            poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
            poseStack.mulPose(Axis.ZP.rotationDegrees(rotation));

            poseStack.translate(-.5, -.5, -.5);
            BlockState state = null;
            if (state == null) {
                if (tile.vein.getType() == Type.VEIN) {
                    state =
                            tile.vein.isOldMineral()
                                    ? IUItem.heavyore.getStateFromMeta(tile.vein.getMeta())
                                    : IUItem.mineral.getStateFromMeta(tile.vein.getMeta());
                } else {
                    state =
                            tile.vein.getType() == Type.OIL
                                    ? IUItem.oilblock.getBlock(0).defaultBlockState()
                                    : IUItem.gasBlock.getBlock(0).defaultBlockState();
                }
            }

            bufferSource.block(state, poseStack, packedLight, OverlayTexture.NO_OVERLAY);

            poseStack.popPose();

            String stack = null;
            if (tile.vein.getType() == Type.VEIN) {
                if (tile.vein.isOldMineral()) {
                    stack =
                            Localization.translate(
                                    new ItemStack(IUItem.heavyore.getItem(tile.vein.getMeta()), 1)
                                            .getItem()
                                            .getDescriptionId());
                } else {
                    stack =
                            Localization.translate(
                                    new ItemStack(IUItem.mineral.getItem(tile.vein.getMeta()), 1)
                                            .getItem()
                                            .getDescriptionId());
                }

            } else if (tile.vein.getType() == Type.OIL) {
                stack =
                        Localization.translate(
                                new ItemStack(IUItem.oilblock.getItem())
                                        .getItem()
                                        .getDescriptionId());
            } else if (tile.vein.getType() == Type.GAS) {
                stack =
                        Localization.translate(
                                FluidName.fluidgas
                                        .getInstance()
                                        .get()
                                        .getFluidType()
                                        .getDescriptionId());
            }

            final int col = tile.vein.getCol();
            final boolean isOil =
                    tile.vein.getType() == Type.OIL || tile.vein.getType() == Type.GAS;
            int colmax = tile.vein.getMaxCol();

            int variety = tile.vein.getMeta() / 3;
            int type = tile.vein.getMeta() % 3;
            String varietyString = variety == 0 ? "iu.sweet_oil" : "iu.sour_oil";
            String typeString =
                    type == 0 ? "iu.light_oil" : type == 1 ? "iu.medium_oil" : "iu.heavy_oil";
            Component itextcomponent;
            if (isOil) {
                if (tile.vein.getType() != Type.GAS) {
                    itextcomponent =
                            Component.literal(
                                            Localization.translate(varietyString)
                                                    + " "
                                                    + Localization.translate(typeString))
                                    .append(Component.literal(" " + stack));
                } else {
                    itextcomponent = Component.literal(stack);
                }
            } else {
                itextcomponent = Component.literal(stack);
            }

            Component itextcomponent1 =
                    Component.literal(
                            col + (isOil ? "mb" : "") + "/" + colmax + (isOil ? "mb" : ""));
            poseStack.translate(0.5, 2.15f, 0.5);
            drawNameplate(itextcomponent, poseStack, bufferSource, packedLight);
            poseStack.translate(0, -0.25f, 0);
            drawNameplate(itextcomponent1, poseStack, bufferSource, packedLight);
        }
    }

    private void drawNameplate(Component text, PoseStack poseStack, State buffer, int packedLight) {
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
    public AABB getRenderBoundingBox(BlockEntityQuarryVein tile) {
        return MachineryRenderer.bounds(tile);
    }

    @Override
    public int getViewDistance() {
        return MachineryRenderer.viewDistance();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntityQuarryVein tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        state.blocks.clear();
        state.texts.clear();
        MachineryRenderer.extractMachine(tile, state, partialTicks, cameraPosition);
        if (tile.getLevel() != null
                && MachineryRenderer.distanceSquared(tile, cameraPosition) <= 48 * 48) {
            prepareRenderState(
                    tile,
                    partialTicks,
                    new PoseStack(),
                    state,
                    state.lightCoords,
                    OverlayTexture.NO_OVERLAY);
        }
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        MachineryRenderer.submitMachine(state, pose, collector);
        for (var block : state.blocks) {
            pose.pushPose();
            try {
                pose.mulPose(block.transform());
                block.model().submitMultiLayer(pose, collector, block.light(), block.overlay(), 0);
            } finally {
                pose.popPose();
            }
        }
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

    public static final class State extends MachineryRenderer.State {
        private final List<BlockPlacement> blocks = new ArrayList<>();
        private final List<TextPlacement> texts = new ArrayList<>();

        private void block(BlockState block, PoseStack pose, int light, int overlay) {
            var model = new BlockModelRenderState();
            Minecraft.getInstance()
                    .getBlockModelResolver()
                    .update(model, block, BlockDisplayContext.create());
            blockState(model, pose, light, overlay);
        }

        private void blockState(
                BlockModelRenderState model, PoseStack pose, int light, int overlay) {
            if (!model.isEmpty())
                blocks.add(
                        new BlockPlacement(
                                model, new Matrix4f(pose.last().pose()), light, overlay));
        }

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

    private record BlockPlacement(
            BlockModelRenderState model, Matrix4f transform, int light, int overlay) {}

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
