package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.render.base.SpacePreviewGeometry;
import com.mojang.math.Axis;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class ScannerPreviewPictureInPicture extends PictureInPictureRenderer<ScannerPreviewPictureInPicture.State> {
    private ScannerPreviewPictureInPicture(MultiBufferSource.BufferSource buffers) {
        super(buffers);
    }

    @SubscribeEvent
    public static void register(RegisterPictureInPictureRenderersEvent event) {
        event.register(State.class, ScannerPreviewPictureInPicture::new);
    }

    public static void submit(GuiGraphicsExtractor graphics, int x, int y, int width, int height, Scene scene) {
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
            graphics.submitPictureInPictureRenderState(new State(x, y, x + width, y + height, pose, scissor, bounds, scene));
        }
    }

    static void submitTexturedCube(GuiGraphicsExtractor graphics, Identifier texture, float x, float y,
                                   float size, float yaw, float pitch, float roll) {
        if (texture == null || size <= 0) return;
        float extent = size * 0.866026F + 1.0F;
        int left = Mth.floor(x - extent);
        int top = Mth.floor(y - extent);
        int width = Mth.ceil(x + extent) - left;
        int height = Mth.ceil(y + extent) - top;
        submit(graphics, left, top, width, height, (pose, buffers) -> {
            pose.translate(x - left, y - top, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(roll));
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            SpacePreviewGeometry.drawCube(pose, texture, size, -1);
        });
    }


    public static float depthScale(PoseStack pose, float xyScale, double radius) {
        float guiScale = Math.max(0.001F, Math.abs(pose.last().pose().m00()));
        return Math.min(xyScale, (float) (150.0D / (Math.max(1.0D, radius) * guiScale)));
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected void renderToTexture(State state, PoseStack pose) {
        float guiScale = pose.last().pose().m00();
        pose.setIdentity();
        pose.scale(guiScale, guiScale, guiScale);
        state.scene().render(pose, this.bufferSource);
    }

    @Override
    protected String getTextureLabel() {
        return "Industrial Upgrade scanner preview";
    }

    @FunctionalInterface
    public interface Scene {
        void render(PoseStack pose, MultiBufferSource.BufferSource buffers);
    }

    public record State(int x0, int y0, int x1, int y1, Matrix3x2f pose,
                        @Nullable ScreenRectangle scissorArea, ScreenRectangle bounds, Scene scene)
            implements PictureInPictureRenderState {
        @Override
        public float scale() {
            return 1.0F;
        }
    }
}
