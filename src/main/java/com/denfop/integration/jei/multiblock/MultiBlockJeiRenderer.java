package com.denfop.integration.jei.multiblock;

import com.denfop.api.multiblock.MultiBlockStructure;
import com.denfop.api.multiblock.preview.BrightMultiblockGeometry;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.denfop.Constants;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import org.joml.Matrix3x2f;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import javax.annotation.Nullable;
import java.util.Map;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class MultiBlockJeiRenderer {

    private static final int LAYER_INTERVAL_TICKS = 24;
    private static final int LAYER_DROP_ANIMATION_TICKS = 7;
    private static final float LAYER_DROP_DISTANCE = 0.75F;

    private MultiBlockJeiRenderer() {}

    @Nullable
    public static HoveredBlock render(
            final GuiGraphicsExtractor guiGraphics,
            final MultiBlockStructure structure,
            final int x,
            final int y,
            final int width,
            final int height,
            final double mouseX,
            final double mouseY,
            final LayerMode layerMode,
            final int manualLayerIndex,
            final float yaw,
            final float pitch) {
        if (!canRender(structure) || width <= 0 || height <= 0) {
            return null;
        }

        final HoveredBlock hovered =
                findHoveredBlock(
                        structure,
                        x,
                        y,
                        width,
                        height,
                        mouseX,
                        mouseY,
                        layerMode,
                        manualLayerIndex,
                        yaw,
                        pitch);

        int visibleY =
                structure.minHeight + getVisibleLayerIndex(structure, layerMode, manualLayerIndex);
        float drop = getLayerDropOffset(structure, layerMode);
        List<PreviewEntry> entries = new ArrayList<>();
        for (var entry : structure.ItemStackMap.entrySet()) {
            BlockPos pos = entry.getKey();
            ItemStack stack = entry.getValue();
            if (pos == null
                    || stack == null
                    || stack.isEmpty()
                    || !isLayerVisible(pos.getY(), structure, layerMode, visibleY)) continue;
            entries.add(
                    new PreviewEntry(
                            pos.immutable(),
                            stack.copy(),
                            structure.RotationMap.getOrDefault(pos, Direction.NORTH),
                            layerMode == LayerMode.AUTO && pos.getY() == visibleY ? drop : 0));
        }
        Matrix3x2f pose = new Matrix3x2f(guiGraphics.pose());
        ScreenRectangle scissor = guiGraphics.peekScissorStack();
        ScreenRectangle bounds = new ScreenRectangle(x, y, width, height).transformMaxBounds(pose);
        if (scissor != null) bounds = scissor.intersection(bounds);
        if (bounds != null) {
            Matrix4f camera =
                    createProjectionMatrix(structure, 0, 0, width, height, yaw, pitch).m32(0);
            guiGraphics.submitPictureInPictureRenderState(
                    new PreviewState(
                            x,
                            y,
                            x + width,
                            y + height,
                            pose,
                            scissor,
                            bounds,
                            camera,
                            List.copyOf(entries),
                            hovered == null ? null : hovered.relativePos()));
        }

        return hovered;
    }

    @Nullable
    public static HoveredBlock findHoveredBlock(
            final MultiBlockStructure structure,
            final int x,
            final int y,
            final int width,
            final int height,
            final double mouseX,
            final double mouseY,
            final LayerMode layerMode,
            final int manualLayerIndex,
            final float yaw,
            final float pitch) {
        if (!canRender(structure)) {
            return null;
        }

        if (mouseX < x || mouseY < y || mouseX >= x + width || mouseY >= y + height) {
            return null;
        }

        final Matrix4f matrix = createProjectionMatrix(structure, x, y, width, height, yaw, pitch);
        final int visibleLayerIndex = getVisibleLayerIndex(structure, layerMode, manualLayerIndex);
        final int visibleY = structure.minHeight + visibleLayerIndex;

        HoveredBlock result = null;
        double bestScore = Double.MAX_VALUE;

        for (final Map.Entry<BlockPos, ItemStack> entry : structure.ItemStackMap.entrySet()) {
            final BlockPos pos = entry.getKey();
            final ItemStack stack = entry.getValue();

            if (pos == null || stack == null || stack.isEmpty()) {
                continue;
            }

            if (!isLayerVisible(pos.getY(), structure, layerMode, visibleY)) {
                continue;
            }

            final double[] projected = projectToScreen(pos, matrix);

            final double dx = mouseX - projected[0];
            final double dy = mouseY - projected[1];
            final double distanceSq = dx * dx + dy * dy;

            if (distanceSq > 225.0D) {
                continue;
            }

            final double score = distanceSq - projected[2] * 0.001D;
            if (score < bestScore) {
                bestScore = score;
                result =
                        new HoveredBlock(
                                pos.immutable(),
                                stack.copy(),
                                structure.RotationMap.getOrDefault(pos, Direction.NORTH));
            }
        }

        return result;
    }

    public static int getVisibleLayerIndex(
            final MultiBlockStructure structure,
            final LayerMode layerMode,
            final int manualLayerIndex) {
        if (!canRender(structure)) {
            return 0;
        }

        final int layerCount = getLayerCount(structure);

        if (layerMode == LayerMode.ALL) {
            return layerCount - 1;
        }

        if (layerMode == LayerMode.SINGLE) {
            return Mth.clamp(manualLayerIndex, 0, layerCount - 1);
        }

        final long ticks = getRenderTicks();
        return (int) ((ticks / LAYER_INTERVAL_TICKS) % layerCount);
    }

    private static boolean isLayerVisible(
            final int blockY,
            final MultiBlockStructure structure,
            final LayerMode layerMode,
            final int visibleY) {
        if (layerMode == LayerMode.ALL) {
            return true;
        }

        if (layerMode == LayerMode.SINGLE) {
            return blockY == visibleY;
        }

        return blockY <= visibleY;
    }

    @SubscribeEvent
    public static void register(RegisterPictureInPictureRenderersEvent event) {
        event.register(PreviewState.class, PreviewRenderer::new);
    }

    private record PreviewEntry(BlockPos pos, ItemStack stack, Direction direction, float drop) {}

    public record PreviewState(
            int x0,
            int y0,
            int x1,
            int y1,
            Matrix3x2f pose,
            @Nullable ScreenRectangle scissorArea,
            ScreenRectangle bounds,
            Matrix4f camera,
            List<PreviewEntry> entries,
            @Nullable BlockPos hovered)
            implements PictureInPictureRenderState {
        @Override
        public float scale() {
            return 1;
        }
    }

    private static final class PreviewRenderer extends PictureInPictureRenderer<PreviewState> {
        private static final BlockDisplayContext BLOCK_CONTEXT = BlockDisplayContext.create();

        private PreviewRenderer(MultiBufferSource.BufferSource buffers) {
            super(buffers);
        }

        @Override
        public Class<PreviewState> getRenderStateClass() {
            return PreviewState.class;
        }

        @Override
        protected String getTextureLabel() {
            return "Industrial Upgrade JEI multiblock";
        }

        @Override
        protected void renderToTexture(PreviewState state, PoseStack pose) {
            float guiScale = pose.last().pose().m00();
            pose.setIdentity();
            pose.scale(guiScale, guiScale, guiScale);
            pose.mulPose(state.camera());
            Minecraft minecraft = Minecraft.getInstance();
            var dispatcher = minecraft.gameRenderer.getFeatureRenderDispatcher();
            var collector = dispatcher.getSubmitNodeStorage();
            var lights = RenderSystem.getShaderLights();
            minecraft.gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
            BrightMultiblockGeometry geometry = new BrightMultiblockGeometry();
            try {
                for (PreviewEntry entry : state.entries()) {
                    BlockPos pos = entry.pos();
                    pose.pushPose();
                    try {
                        if (entry.stack().getItem() instanceof BlockItem blockItem) {
                            pose.translate(pos.getX(), pos.getY() + entry.drop(), pos.getZ());
                            var model = new BlockModelRenderState();
                            minecraft
                                    .getBlockModelResolver()
                                    .update(
                                            model,
                                            applyDirectionToState(
                                                    blockItem.getBlock().defaultBlockState(),
                                                    entry.direction()),
                                            BLOCK_CONTEXT);
                            if (!geometry.collect(model, pose)) {
                                model.submitMultiLayer(
                                        pose,
                                        collector,
                                        LightCoordsUtil.FULL_BRIGHT,
                                        OverlayTexture.NO_OVERLAY,
                                        0);
                            }
                        } else {
                            pose.translate(
                                    pos.getX() + .5F,
                                    pos.getY() + .5F + entry.drop(),
                                    pos.getZ() + .5F);
                            applyItemDirectionRotation(pose, entry.direction());
                            var model = new ItemStackRenderState();
                            minecraft
                                    .getItemModelResolver()
                                    .updateForTopItem(
                                            model,
                                            entry.stack(),
                                            ItemDisplayContext.FIXED,
                                            minecraft.level,
                                            null,
                                            0);
                            model.submit(
                                    pose,
                                    collector,
                                    LightCoordsUtil.FULL_BRIGHT,
                                    OverlayTexture.NO_OVERLAY,
                                    0);
                        }
                    } finally {
                        pose.popPose();
                    }
                }
                geometry.drawOpaque(this.bufferSource);
                dispatcher.renderAllFeatures();
                this.bufferSource.endBatch();
                geometry.drawTranslucent(this.bufferSource);
                if (state.hovered() != null) {
                    BlockPos pos = state.hovered();
                    ShapeRenderer.renderShape(
                            pose,
                            this.bufferSource.getBuffer(RenderTypes.lines()),
                            Shapes.box(-.002, -.002, -.002, 1.002, 1.002, 1.002),
                            pos.getX(),
                            pos.getY(),
                            pos.getZ(),
                            0xFF59D9FF,
                            2F);
                    this.bufferSource.endBatch();
                }
            } finally {
                RenderSystem.setShaderLights(lights);
            }
        }
    }

    private static BlockState applyDirectionToState(
            final BlockState state, final Direction direction) {
        final Direction safeDirection = direction == null ? Direction.NORTH : direction;

        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.setValue(BlockStateProperties.FACING, safeDirection);
        }

        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            final Direction horizontal =
                    safeDirection.getAxis().isVertical() ? Direction.NORTH : safeDirection;
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, horizontal);
        }

        if (state.hasProperty(BlockStateProperties.AXIS)) {
            return state.setValue(BlockStateProperties.AXIS, safeDirection.getAxis());
        }

        for (final var property : state.getProperties()) {
            if (property instanceof EnumProperty<?> knownEnum
                    && knownEnum.getValueClass() == Direction.class) {
                @SuppressWarnings("unchecked")
                EnumProperty<Direction> directionProperty = (EnumProperty<Direction>) knownEnum;
                if (directionProperty.getPossibleValues().contains(safeDirection)) {
                    return state.setValue(directionProperty, safeDirection);
                }

                final Direction horizontal =
                        safeDirection.getAxis().isVertical() ? Direction.NORTH : safeDirection;
                if (directionProperty.getPossibleValues().contains(horizontal)) {
                    return state.setValue(directionProperty, horizontal);
                }
            }
        }

        return state;
    }

    private static void applyItemDirectionRotation(
            final PoseStack poseStack, final Direction direction) {
        final Direction safeDirection = direction == null ? Direction.NORTH : direction;

        switch (safeDirection) {
            case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            default -> {}
        }
    }

    private static Matrix4f createProjectionMatrix(
            final MultiBlockStructure structure,
            final int x,
            final int y,
            final int width,
            final int height,
            final float yaw,
            final float pitch) {
        final int centerX = x + width / 2;
        final int centerY = y + height / 2 + Mth.clamp(height / 14, 3, 10);
        final float scale = computeFitScale(structure, width, height);

        return new Matrix4f()
                .translation(centerX, centerY, 420.0F)
                .scale(scale, -scale, scale)
                .rotate(Axis.XP.rotationDegrees(pitch))
                .rotate(Axis.YP.rotationDegrees(yaw))
                .translate(-getCenterX(structure), -getCenterY(structure), -getCenterZ(structure));
    }

    private static float computeFitScale(
            final MultiBlockStructure structure, final int width, final int height) {
        final int sizeX = Math.max(1, structure.maxLength - structure.minLength + 1);
        final int sizeY = Math.max(1, structure.maxHeight - structure.minHeight + 1);
        final int sizeZ = Math.max(1, structure.maxWeight - structure.minWeight + 1);

        final float safeWidth = Math.max(24.0F, width - 16.0F);
        final float safeHeight = Math.max(24.0F, height - 14.0F);

        final float projectedWidth = Math.max(1.0F, (sizeX + sizeZ) * 0.72F);
        final float projectedHeight = Math.max(1.0F, sizeY + (sizeX + sizeZ) * 0.26F);

        final float byWidth = safeWidth / projectedWidth;
        final float byHeight = safeHeight / projectedHeight;

        return Mth.clamp(Math.min(byWidth, byHeight), 4.0F, 24.0F);
    }

    private static float getLayerDropOffset(
            final MultiBlockStructure structure, final LayerMode layerMode) {
        if (layerMode != LayerMode.AUTO || getLayerCount(structure) <= 1) {
            return 0.0F;
        }

        final long localTick = getRenderTicks() % LAYER_INTERVAL_TICKS;
        final float progress =
                Mth.clamp((float) localTick / (float) LAYER_DROP_ANIMATION_TICKS, 0.0F, 1.0F);

        final float inv = 1.0F - progress;
        final float eased = 1.0F - inv * inv * inv;

        return (1.0F - eased) * LAYER_DROP_DISTANCE;
    }

    private static double[] projectToScreen(final BlockPos pos, final Matrix4f matrix) {
        final Vector4f vector =
                new Vector4f(pos.getX() + 0.5F, pos.getY() + 0.5F, pos.getZ() + 0.5F, 1.0F);

        vector.mul(matrix);

        return new double[] {vector.x(), vector.y(), vector.z()};
    }

    private static boolean canRender(final MultiBlockStructure structure) {
        return structure != null
                && structure.ItemStackMap != null
                && !structure.ItemStackMap.isEmpty();
    }

    private static int getLayerCount(final MultiBlockStructure structure) {
        if (!canRender(structure)) {
            return 0;
        }

        return Math.max(1, structure.maxHeight - structure.minHeight + 1);
    }

    private static float getCenterX(final MultiBlockStructure structure) {
        return (structure.minLength + structure.maxLength + 1) / 2.0F;
    }

    private static float getCenterY(final MultiBlockStructure structure) {
        return (structure.minHeight + structure.maxHeight + 1) / 2.0F;
    }

    private static float getCenterZ(final MultiBlockStructure structure) {
        return (structure.minWeight + structure.maxWeight + 1) / 2.0F;
    }

    private static long getRenderTicks() {
        final Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.level != null) {
            return minecraft.level.getGameTime();
        }

        return Util.getMillis() / 50L;
    }

    public enum LayerMode {
        AUTO,
        ALL,
        SINGLE
    }

    public record HoveredBlock(BlockPos relativePos, ItemStack stack, Direction direction) {}
}
