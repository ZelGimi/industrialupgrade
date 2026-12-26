package com.denfop.screen.cable;

import com.denfop.Constants;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class CablePreviewPictureInPicture
        extends PictureInPictureRenderer<CablePreviewPictureInPicture.State> {
    private static final BlockDisplayContext BLOCK_CONTEXT = BlockDisplayContext.create();
    private static final AABB NEIGHBOR_OUTLINE = new AABB(0, 0, 0, 1, 1, 1).inflate(0.002D);
    private final BlockModelRenderState block = new BlockModelRenderState();

    private CablePreviewPictureInPicture(MultiBufferSource.BufferSource buffers) {
        super(buffers);
    }

    @SubscribeEvent
    public static void register(RegisterPictureInPictureRenderersEvent event) {
        event.register(State.class, CablePreviewPictureInPicture::new);
    }

    static void submit(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            CablePreviewStateFactory.PreparedPreview preview,
            Set<Direction> blacklist,
            @Nullable CablePreviewHitResult hovered,
            Map<Direction, BlockState> neighbors,
            float yaw,
            float pitch,
            float zoom,
            boolean outlineNeighbors) {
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
                            preview,
                            Set.copyOf(blacklist),
                            hovered,
                            Map.copyOf(neighbors),
                            yaw,
                            pitch,
                            zoom,
                            outlineNeighbors));
        }
    }

    @Override
    protected void renderToTexture(State state, PoseStack pose) {
        float guiScale = pose.last().pose().m00();
        pose.setIdentity();

        pose.scale(guiScale, guiScale, -guiScale);
        pose.mulPose(
                CablePreviewRenderer.cameraTransform(
                        0,
                        0,
                        state.x1() - state.x0(),
                        state.y1() - state.y0(),
                        0,
                        state.yaw(),
                        state.pitch(),
                        state.zoom()));

        Minecraft minecraft = Minecraft.getInstance();
        var dispatcher = minecraft.gameRenderer.getFeatureRenderDispatcher();
        var lights = RenderSystem.getShaderLights();
        float lineWidth = Math.max(2.5F, minecraft.getWindow().getWidth() / 1920.0F * 2.5F);
        minecraft.gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
        try {
            for (Direction direction : Direction.values()) {
                BlockState neighbor = state.neighbors().get(direction);
                if (neighbor == null || neighbor.isAir()) {
                    continue;
                }
                pose.pushPose();
                try {
                    pose.translate(
                            direction.getStepX(), direction.getStepY(), direction.getStepZ());
                    submitBlock(minecraft, pose, dispatcher.getSubmitNodeStorage(), neighbor);
                } finally {
                    pose.popPose();
                }
            }
            submitBlock(
                    minecraft, pose, dispatcher.getSubmitNodeStorage(), state.preview().state());
            dispatcher.renderAllFeatures();
            this.bufferSource.endBatch();

            if (state.outlineNeighbors()) {
                for (Direction direction : Direction.values()) {
                    pose.pushPose();
                    try {
                        pose.translate(
                                direction.getStepX(), direction.getStepY(), direction.getStepZ());
                        int color =
                                state.neighbors().containsKey(direction)
                                        ? ARGB.colorFromFloat(0.82F, 0.62F, 0.75F, 0.95F)
                                        : ARGB.colorFromFloat(0.45F, 0.36F, 0.42F, 0.62F);
                        drawOutline(pose, NEIGHBOR_OUTLINE, color, lineWidth);
                    } finally {
                        pose.popPose();
                    }
                }
            }
            for (CablePreviewPart part : CablePreviewPart.values()) {
                int color = getOutlineColor(state, part);
                for (AABB box : state.preview().boxes(part)) {
                    drawOutline(pose, box.inflate(0.003D), color, lineWidth);
                }
            }
            this.bufferSource.endBatch();
        } finally {
            RenderSystem.setShaderLights(lights);
        }
    }

    private void submitBlock(
            Minecraft minecraft, PoseStack pose, SubmitNodeCollector collector, BlockState state) {
        minecraft.getBlockModelResolver().update(this.block, state, BLOCK_CONTEXT);
        this.block.submitMultiLayer(
                pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
    }

    private void drawOutline(PoseStack pose, AABB box, int color, float lineWidth) {
        ShapeRenderer.renderShape(
                pose,
                this.bufferSource.getBuffer(RenderTypes.lines()),
                Shapes.create(box),
                0,
                0,
                0,
                color,
                lineWidth);
    }

    private static int getOutlineColor(State state, CablePreviewPart part) {
        if (state.hovered() != null && state.hovered().part() == part) {
            return ARGB.colorFromFloat(1.0F, 0.18F, 0.82F, 1.0F);
        }
        if (part == CablePreviewPart.CENTER) {
            return ARGB.colorFromFloat(0.45F, 0.76F, 0.82F, 0.92F);
        }
        return state.blacklist().contains(part.direction())
                ? ARGB.colorFromFloat(0.78F, 1.0F, 0.42F, 0.30F)
                : ARGB.colorFromFloat(0.74F, 0.24F, 1.0F, 0.52F);
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected String getTextureLabel() {
        return "Industrial Upgrade cable preview";
    }

    public record State(
            int x0,
            int y0,
            int x1,
            int y1,
            Matrix3x2f pose,
            @Nullable ScreenRectangle scissorArea,
            ScreenRectangle bounds,
            CablePreviewStateFactory.PreparedPreview preview,
            Set<Direction> blacklist,
            @Nullable CablePreviewHitResult hovered,
            Map<Direction, BlockState> neighbors,
            float yaw,
            float pitch,
            float zoom,
            boolean outlineNeighbors)
            implements PictureInPictureRenderState {
        @Override
        public float scale() {
            return 1.0F;
        }
    }
}
