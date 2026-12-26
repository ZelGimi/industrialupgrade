package com.denfop.screen;

import com.denfop.Constants;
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

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class VeinScannerPictureInPicture extends PictureInPictureRenderer<VeinScannerPictureInPicture.State> {

    private VeinScannerPictureInPicture(MultiBufferSource.BufferSource bufferSource) {
        super(bufferSource);
    }

    @SubscribeEvent
    public static void register(RegisterPictureInPictureRenderersEvent event) {
        event.register(State.class, VeinScannerPictureInPicture::new);
    }

    static void submit(GuiGraphicsExtractor graphics, ScreenVeinSensor<?> screen,
                       int x, int y, int width, int height, float sceneScale) {
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.peekScissorStack();
        ScreenRectangle bounds = new ScreenRectangle(x, y, width, height).transformMaxBounds(pose);
        if (scissor != null) {
            bounds = scissor.intersection(bounds);
        }
        if (bounds != null) {
            graphics.submitPictureInPictureRenderState(
                    new State(screen, x, y, x + width, y + height, sceneScale, pose, scissor, bounds));
        }
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected void renderToTexture(State state, PoseStack pose) {
        float guiScale = pose.last().pose().m00();
        pose.setIdentity();
        state.screen().renderSceneToTexture(pose, this.bufferSource, guiScale, state.sceneScale(),
                state.x1() - state.x0(), state.y1() - state.y0());
    }

    @Override
    protected String getTextureLabel() {
        return "Industrial Upgrade vein scanner scene";
    }

    public record State(ScreenVeinSensor<?> screen, int x0, int y0, int x1, int y1, float sceneScale,
                        Matrix3x2f pose, ScreenRectangle scissorArea, ScreenRectangle bounds)
            implements PictureInPictureRenderState {
        @Override
        public float scale() {
            return 1.0F;
        }
    }
}
