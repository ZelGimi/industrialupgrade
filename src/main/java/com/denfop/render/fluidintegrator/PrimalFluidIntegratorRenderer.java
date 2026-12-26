package com.denfop.render.fluidintegrator;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import java.util.IdentityHashMap;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.util.FormattedCharSequence;

import com.denfop.blockentity.mechanism.BlockEntityPrimalFluidIntegrator;
import com.denfop.render.RenderFluidBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import static net.minecraft.world.item.ItemDisplayContext.GROUND;

public class PrimalFluidIntegratorRenderer
        implements BlockEntityRenderer<
                BlockEntityPrimalFluidIntegrator, PrimalFluidIntegratorRenderer.State> {

    private final BlockEntityRendererProvider.Context contex;
    private float rotation = 0;
    private float prevRotation = 0;

    public PrimalFluidIntegratorRenderer(BlockEntityRendererProvider.Context p_173636_) {
        this.contex = p_173636_;
    }

    private void prepareRenderState(
            BlockEntityPrimalFluidIntegrator tile,
            float partialTicks,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int packedOverlay) {

        renderTanks(tile, poseStack, bufferSource, packedLight, packedOverlay);

        ItemStack itemStack = tile.inputSlotA.get(0);
        if (!itemStack.isEmpty()) {
            poseStack.pushPose();

            float scale =
                    Math.min(
                            1.0f,
                            tile.fluidTank1.getFluidAmount()
                                    / (float) tile.fluidTank1.getCapacity());
            Vec3 offset = getOffset(tile.getFacing(), scale);
            poseStack.translate(offset.x, offset.y, offset.z);

            if (scale > 0.1f) {
                poseStack.mulPose(Axis.XP.rotationDegrees(rotation));
                poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
                poseStack.mulPose(Axis.ZP.rotationDegrees(rotation));
            } else {
                poseStack.mulPose(Axis.XP.rotationDegrees(90));
            }

            poseStack.scale(0.9f, 0.9f, 0.9f);

            bufferSource.item(
                    itemStack, GROUND, packedLight, packedOverlay, poseStack, tile.getLevel(), 0);

            poseStack.popPose();
        }

        BlockPos cameraPos = tile.getBlockPos();
        HitResult hitResult = Minecraft.getInstance().hitResult;
        if (hitResult instanceof BlockHitResult blockHit
                && (cameraPos.equals(blockHit.getBlockPos())
                        || cameraPos.above().equals(blockHit.getBlockPos()))) {

            String text = (int) (tile.getProgress() * 100) + "%";
            poseStack.pushPose();
            poseStack.translate(0.5, 1.5, 0.5);

            Component text1 = Component.literal(text);

            renderFloatingText(text1, poseStack, bufferSource, packedLight);
            poseStack.translate(0, -0.25, 0);
            poseStack.popPose();
        }

        ItemStack outputStack = tile.outputSlot.get(0);
        if (!outputStack.isEmpty()) {
            poseStack.pushPose();

            Vec3 outputOffset = getOutputOffset(tile.getFacing());
            poseStack.translate(outputOffset.x, outputOffset.y, outputOffset.z);
            poseStack.mulPose(Axis.XP.rotationDegrees(90));

            bufferSource.item(
                    outputStack, GROUND, packedLight, packedOverlay, poseStack, tile.getLevel(), 0);

            poseStack.popPose();
        }

        rotation = prevRotation + (rotation - prevRotation) * partialTicks;
        prevRotation = rotation;
        rotation += 0.25f;
    }

    private void renderTanks(
            BlockEntityPrimalFluidIntegrator tile,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int packedOverlay) {
        if (!tile.fluidTank1.getFluid().isEmpty()) {
            poseStack.pushPose();
            final float scale =
                    tile.fluidTank1.getFluidAmount() * 0.75F / tile.fluidTank1.getCapacity();
            switch (tile.facing) {
                case 2:
                    poseStack.translate(0.44 + 0.19, 0.3, +0.19 + 0.19);
                    break;
                case 3:
                    poseStack.translate(-0.06 + 0.19, 0.3, +0.19 + 0.19);
                    break;
                case 4:
                    poseStack.translate(+0.19 + 0.19, 0.3, -0.059 + 0.19);
                    break;
                case 5:
                    poseStack.translate(0.19 + 0.19, 0.3, +0.44 + 0.19);
                    break;
            }
            bufferSource.fluids.add(
                    RenderFluidBlock.extractFluid(
                            tile.fluidTank1.getFluid(),
                            tile.getLevel(),
                            tile.getPos(),
                            poseStack,
                            scale,
                            0.62f));
            poseStack.popPose();
        }
        if (!tile.fluidTank2.getFluid().isEmpty()) {
            poseStack.pushPose();
            final float scale =
                    tile.fluidTank2.getFluidAmount() * 0.7F / tile.fluidTank2.getCapacity();
            switch (tile.facing) {
                case 2:
                    poseStack.translate(-0.24 + 0.25, +0.15, +0.26 + 0.25);
                    break;
                case 3:
                    poseStack.translate(+0.76 + 0.25, +0.15, +0.26 + 0.25);
                    break;
                case 4:
                    poseStack.translate(+0.26 + 0.25, +0.15, +0.76 + 0.25);
                    break;
                case 5:
                    poseStack.translate(+0.26 + 0.25, +0.15, -0.24 + 0.25);
                    break;
            }
            bufferSource.fluids.add(
                    RenderFluidBlock.extractFluid(
                            tile.fluidTank2.getFluid(),
                            tile.getLevel(),
                            tile.getPos(),
                            poseStack,
                            scale,
                            0.49f,
                            1));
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

    private Vec3 getOffset(Direction facing, float scale) {
        return switch (facing) {
            case SOUTH -> new Vec3(0.2, 0.3 + 0.6 * scale, 0.5);
            case NORTH -> new Vec3(0.75, 0.3 + 0.6 * scale, 0.5);
            case WEST -> new Vec3(0.5, 0.3 + 0.6 * scale, 0.2);
            case EAST -> new Vec3(0.5, 0.3 + 0.6 * scale, 0.75);
            default -> Vec3.ZERO;
        };
    }

    private Vec3 getOutputOffset(Direction facing) {
        return switch (facing) {
            case SOUTH -> new Vec3(1.0, 0.87, 0.5);
            case NORTH -> new Vec3(0.0, 0.87, 0.5);
            case WEST -> new Vec3(0.5, 0.87, 0.9);
            case EAST -> new Vec3(0.5, 0.87, -0.1);
            default -> Vec3.ZERO;
        };
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityPrimalFluidIntegrator tile) {
        return new AABB(tile.getBlockPos()).expandTowards(0.0, 1.0, 0.0).inflate(1.25, 0.0, 1.25);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntityPrimalFluidIntegrator tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        state.items.clear();
        state.itemModels.clear();
        state.fluids.clear();
        state.texts.clear();
        try {
            prepareRenderState(
                    tile,
                    partialTicks,
                    new PoseStack(),
                    state,
                    state.lightCoords,
                    OverlayTexture.NO_OVERLAY);
        } finally {
            state.itemModels.clear();
        }
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (var item : state.items) {
            pose.pushPose();
            try {
                pose.mulPose(item.transform());
                item.model().submit(pose, collector, item.light(), item.overlay(), 0);
            } finally {
                pose.popPose();
            }
        }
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
        private final List<ItemPlacement> items = new ArrayList<>();
        private final Map<ItemStack, EnumMap<ItemDisplayContext, ItemStackRenderState>> itemModels =
                new IdentityHashMap<>();
        private final List<RenderFluidBlock.FluidRenderState> fluids = new ArrayList<>();
        private final List<TextPlacement> texts = new ArrayList<>();

        private ItemStackRenderState resolveItem(
                ItemStack stack, ItemDisplayContext context, Level level, int seed) {
            if (seed != 0) return resolve(stack, context, level, seed);
            return itemModels
                    .computeIfAbsent(stack, ignored -> new EnumMap<>(ItemDisplayContext.class))
                    .computeIfAbsent(context, ignored -> resolve(stack, context, level, seed));
        }

        private static ItemStackRenderState resolve(
                ItemStack stack, ItemDisplayContext context, Level level, int seed) {
            var model = new ItemStackRenderState();
            Minecraft.getInstance()
                    .getItemModelResolver()
                    .updateForTopItem(model, stack, context, level, null, seed);
            return model;
        }

        private void item(
                ItemStack stack,
                ItemDisplayContext context,
                int light,
                int overlay,
                PoseStack pose,
                Level level,
                int seed) {
            if (!stack.isEmpty())
                itemState(resolveItem(stack, context, level, seed), pose, light, overlay);
        }

        private void itemState(ItemStackRenderState model, PoseStack pose, int light, int overlay) {
            if (!model.isEmpty())
                items.add(
                        new ItemPlacement(model, new Matrix4f(pose.last().pose()), light, overlay));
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

    private record ItemPlacement(
            ItemStackRenderState model, Matrix4f transform, int light, int overlay) {}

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
