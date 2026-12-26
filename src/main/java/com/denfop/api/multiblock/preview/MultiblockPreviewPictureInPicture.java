package com.denfop.api.multiblock.preview;

import com.denfop.Constants;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class MultiblockPreviewPictureInPicture
        extends PictureInPictureRenderer<MultiblockPreviewPictureInPicture.State> {
    private static final BlockDisplayContext BLOCK_CONTEXT = BlockDisplayContext.create();
    private static final int HOVERED_COLOR = ARGB.colorFromFloat(1.0F, 1.0F, 0.35F, 1.0F);
    private static final int CURRENT_COLOR = ARGB.colorFromFloat(1.0F, 0.45F, 1.0F, 1.0F);
    private static final int OTHER_COLOR = ARGB.colorFromFloat(0.9F, 0.25F, 0.65F, 1.0F);
    private static final VoxelShape OUTLINE =
            Shapes.box(-0.005, -0.005, -0.005, 1.005, 1.005, 1.005);

    private MultiblockPreviewPictureInPicture(MultiBufferSource.BufferSource buffers) {
        super(buffers);
    }

    @SubscribeEvent
    public static void register(RegisterPictureInPictureRenderersEvent event) {
        event.register(State.class, MultiblockPreviewPictureInPicture::new);
    }

    static void submit(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            Matrix4f camera,
            MultiblockPreviewModel model,
            int stage,
            boolean layerMode,
            boolean blueprint,
            float dropOffset,
            @Nullable BlockPos hovered) {
        if (width <= 0 || height <= 0) {
            return;
        }
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.peekScissorStack();
        ScreenRectangle bounds = new ScreenRectangle(x, y, width, height).transformMaxBounds(pose);
        if (scissor != null) {
            bounds = scissor.intersection(bounds);
        }
        if (bounds != null) {
            graphics.submitPictureInPictureRenderState(
                    new State(
                            x,
                            y,
                            x + width,
                            y + height,
                            pose,
                            scissor,
                            bounds,
                            camera,
                            model,
                            stage,
                            layerMode,
                            blueprint,
                            dropOffset,
                            hovered));
        }
    }

    @Override
    protected void renderToTexture(State state, PoseStack pose) {
        float guiScale = pose.last().pose().m00();
        pose.setIdentity();
        pose.scale(guiScale, guiScale, guiScale);
        pose.mulPose(state.camera());

        Minecraft minecraft = Minecraft.getInstance();
        var dispatcher = minecraft.gameRenderer.getFeatureRenderDispatcher();
        SubmitNodeCollector collector = dispatcher.getSubmitNodeStorage();
        var lights = RenderSystem.getShaderLights();
        float lineWidth = Math.max(2.5F, minecraft.getWindow().getWidth() / 1920.0F * 2.5F);

        minecraft.gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
        BrightMultiblockGeometry geometry = new BrightMultiblockGeometry();
        try {
            if (state.layerMode()) {
                var layers = state.model().layers();
                for (int i = 0; i <= state.stage() && i < layers.size(); i++) {
                    for (var entry : layers.get(i).entries()) {
                        renderEntry(
                                minecraft,
                                pose,
                                collector,
                                geometry,
                                state,
                                entry,
                                i == state.stage(),
                                lineWidth);
                    }
                }
            } else {
                var entries = state.model().stepEntries();
                for (int i = 0; i <= state.stage() && i < entries.size(); i++) {
                    renderEntry(
                            minecraft,
                            pose,
                            collector,
                            geometry,
                            state,
                            entries.get(i),
                            i == state.stage(),
                            lineWidth);
                }
            }
            if (!state.blueprint()) {
                geometry.drawOpaque(this.bufferSource);
                dispatcher.renderAllFeatures();
                this.bufferSource.endBatch();
                geometry.drawTranslucent(this.bufferSource);
            }
            if (state.hovered() != null) {
                drawOutline(pose, state.hovered(), HOVERED_COLOR, 2.5F);
            }
            this.bufferSource.endBatch();
        } finally {
            RenderSystem.setShaderLights(lights);
        }
    }

    private void renderEntry(
            Minecraft minecraft,
            PoseStack pose,
            SubmitNodeCollector collector,
            BrightMultiblockGeometry geometry,
            State state,
            MultiblockPreviewEntry entry,
            boolean current,
            float lineWidth) {
        BlockPos pos = entry.relativePos();
        if (state.blueprint()) {
            int color = current ? CURRENT_COLOR : OTHER_COLOR;
            pose.pushPose();
            try {
                if (current) pose.translate(0, state.dropOffset(), 0);
                drawOutline(pose, pos, color, lineWidth);
            } finally {
                pose.popPose();
            }
            return;
        }

        float drop = current ? state.dropOffset() : 0.0F;
        pose.pushPose();
        try {
            if (entry.stack().getItem() instanceof BlockItem blockItem) {
                pose.translate(pos.getX(), pos.getY() + drop, pos.getZ());
                BlockState block =
                        applyDirectionToState(
                                blockItem.getBlock().defaultBlockState(), entry.direction());
                BlockModelRenderState blockState = new BlockModelRenderState();
                minecraft.getBlockModelResolver().update(blockState, block, BLOCK_CONTEXT);
                if (!geometry.collect(blockState, pose)) {
                    blockState.submitMultiLayer(
                            pose,
                            collector,
                            LightCoordsUtil.FULL_BRIGHT,
                            OverlayTexture.NO_OVERLAY,
                            0);
                }
            } else {
                pose.translate(pos.getX() + 0.5F, pos.getY() + 0.5F + drop, pos.getZ() + 0.5F);
                applyItemDirectionRotation(pose, entry.direction());
                ItemStackRenderState itemState = new ItemStackRenderState();
                minecraft
                        .getItemModelResolver()
                        .updateForTopItem(
                                itemState,
                                entry.stack(),
                                ItemDisplayContext.FIXED,
                                minecraft.level,
                                null,
                                0);
                itemState.submit(
                        pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            }
        } finally {
            pose.popPose();
        }
    }

    private void drawOutline(PoseStack pose, BlockPos pos, int color, float width) {
        ShapeRenderer.renderShape(
                pose,
                this.bufferSource.getBuffer(RenderTypes.lines()),
                OUTLINE,
                pos.getX(),
                pos.getY(),
                pos.getZ(),
                color,
                width);
    }

    private static void applyItemDirectionRotation(PoseStack pose, Direction direction) {
        switch (direction == null ? Direction.NORTH : direction) {
            case SOUTH -> pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            case EAST -> pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
            case WEST -> pose.mulPose(Axis.YP.rotationDegrees(90.0F));
            default -> {}
        }
    }

    private static BlockState applyDirectionToState(BlockState state, Direction direction) {
        if (direction == null) {
            direction = Direction.NORTH;
        }

        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.setValue(BlockStateProperties.FACING, direction);
        }

        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction horizontal = direction.getAxis().isVertical() ? Direction.NORTH : direction;
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, horizontal);
        }

        if (state.hasProperty(BlockStateProperties.FACING_HOPPER)) {
            return state.setValue(BlockStateProperties.FACING_HOPPER, direction);
        }

        if (state.hasProperty(BlockStateProperties.AXIS)) {
            return state.setValue(BlockStateProperties.AXIS, direction.getAxis());
        }

        for (var property : state.getProperties()) {
            if (property instanceof EnumProperty<?> knownEnum
                    && knownEnum.getValueClass() == Direction.class) {
                @SuppressWarnings("unchecked")
                EnumProperty<Direction> directionProperty = (EnumProperty<Direction>) knownEnum;
                if (directionProperty.getPossibleValues().contains(direction)) {
                    return state.setValue(directionProperty, direction);
                }

                Direction horizontal =
                        direction.getAxis().isVertical() ? Direction.NORTH : direction;
                if (directionProperty.getPossibleValues().contains(horizontal)) {
                    return state.setValue(directionProperty, horizontal);
                }
            }
        }

        return state;
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected String getTextureLabel() {
        return "Industrial Upgrade multiblock preview";
    }

    public record State(
            int x0,
            int y0,
            int x1,
            int y1,
            Matrix3x2f pose,
            @Nullable ScreenRectangle scissorArea,
            ScreenRectangle bounds,
            Matrix4f camera,
            MultiblockPreviewModel model,
            int stage,
            boolean layerMode,
            boolean blueprint,
            float dropOffset,
            @Nullable BlockPos hovered)
            implements PictureInPictureRenderState {
        @Override
        public float scale() {
            return 1.0F;
        }
    }
}
