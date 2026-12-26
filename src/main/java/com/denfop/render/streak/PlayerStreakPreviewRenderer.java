package com.denfop.render.streak;

import com.denfop.Constants;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.joml.Matrix3x2f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class PlayerStreakPreviewRenderer {
    private static final RenderPipeline RIBBON_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/streak_preview"))
            .withCull(false)
            .build();

    @SubscribeEvent
    public static void registerPipeline(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(RIBBON_PIPELINE);
    }


    private PlayerStreakPreviewRenderer() {
    }

    public static void renderPreview(GuiGraphicsExtractor graphics,
                                     int x, int y, int width, int height,
                                     Player player,
                                     PlayerStreakInfo info,
                                     float partialTicks,
                                     int mouseX,
                                     int mouseY) {

        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF0D1016);
        drawPreviewBackground(graphics, x, y, width, height);

        int centerX = x + width / 2;
        int entityY = y + height - 6;
        int scale = Math.min(58, Math.max(40, height - 34));

        float mouseOffsetX = (float) centerX - mouseX;
        float mouseOffsetY = (float) (y + height / 2) - mouseY;

        float yawFactor = (float) Math.atan(mouseOffsetX / 80.0F);
        float pitchFactor = (float) Math.atan(mouseOffsetY / 100.0F);

        float attachX = centerX - scale * 0.18F - yawFactor * 8.0F;
        float attachY = entityY - scale * 1.06F + pitchFactor * 2.0F;

        renderStraightRibbon(
                graphics,
                x,
                y,
                width,
                height,
                attachX,
                attachY,
                scale,
                info,
                partialTicks
        );

        graphics.nextStratum();
        renderPlayerFront(
                graphics,
                player,
                x + 1, y + 1, x + width - 1, y + height - 1,
                entityY, scale, yawFactor, pitchFactor
        );
    }

    public static int resolvePreviewRgb(PlayerStreakInfo info, float partialTicks) {
        float time = getTime(partialTicks);
        return StreakRenderHelper.resolvePackedRgb(info, time);
    }

    private static void drawPreviewBackground(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fillGradient(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF111722, 0xFF0A0D12);

        int floorY = y + height - 22;
        graphics.fill(x + 10, floorY, x + width - 10, floorY + 1, 0x332BC8FF);

        for (int i = 0; i < 5; i++) {
            int lineY = y + 20 + i * 20;
            graphics.fill(x + 8, lineY, x + width - 8, lineY + 1, 0x10FFFFFF);
        }
    }

    private static void renderPlayerFront(GuiGraphicsExtractor graphics, Player player,
                                          int x0, int y0, int x1, int y1, int entityY,
                                          int scale, float yawFactor, float pitchFactor) {
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        var state = dispatcher.getRenderer(player).createRenderState(player, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180.0F + yawFactor * 20.0F;
            living.yRot = yawFactor * 20.0F;
            living.xRot = -pitchFactor * 20.0F;
        }

        Quaternionf pitch = Axis.XP.rotationDegrees(pitchFactor * 20.0F);
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI).mul(pitch);
        float offsetY = (entityY - (y0 + y1) / 2.0F) / scale;
        graphics.entity(state, scale, new Vector3f(0.0F, offsetY, 0.0F), rotation, pitch, x0, y0, x1, y1);
    }

    private static void renderStraightRibbon(GuiGraphicsExtractor graphics,
                                             int x,
                                             int y,
                                             int width,
                                             int height,
                                             float attachX,
                                             float attachY,
                                             float scale,
                                             PlayerStreakInfo info,
                                             float partialTicks) {
        float time = getTime(partialTicks);
        float[] rgba = StreakRenderHelper.resolveColor(info, time, 1.0F);

        int red = Mth.clamp(Math.round(rgba[0] * 255.0F), 0, 255);
        int green = Mth.clamp(Math.round(rgba[1] * 255.0F), 0, 255);
        int blue = Mth.clamp(Math.round(rgba[2] * 255.0F), 0, 255);

        float startX = x + 10.0F;
        float startY = attachY - scale * 0.22F;

        var vertices = new ArrayList<RibbonVertex>(136);
        drawStraightRibbonLayer(
                vertices,
                x, y, width, height,
                startX, startY,
                attachX, attachY,
                red, green, blue,
                scale,
                1.8F,
                0.28F,
                time
        );

        drawStraightRibbonLayer(
                vertices,
                x, y, width, height,
                startX, startY,
                attachX, attachY,
                red, green, blue,
                scale,
                1.0F,
                0.90F,
                time
        );

        if (!vertices.isEmpty() && width > 2 && height > 2) {
            Matrix3x2f pose = new Matrix3x2f(graphics.pose());
            ScreenRectangle clip = new ScreenRectangle(x + 1, y + 1, width - 2, height - 2).transformMaxBounds(pose);
            ScreenRectangle scissor = graphics.peekScissorStack();
            if (scissor != null) {
                clip = scissor.intersection(clip);
            }
            if (clip != null) {
                var texture = Minecraft.getInstance().getTextureManager().getTexture(StreakRenderHelper.TEXTURE);
                var sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.CLAMP_TO_EDGE,
                        FilterMode.LINEAR, FilterMode.LINEAR, false);
                graphics.submitGuiElementRenderState(new RibbonState(pose, List.copyOf(vertices),
                        TextureSetup.singleTexture(texture.getTextureView(), sampler), clip));
            }
        }
    }

    private static void drawStraightRibbonLayer(List<RibbonVertex> vertices,
                                                int previewX,
                                                int previewY,
                                                int previewWidth,
                                                int previewHeight,
                                                float startX,
                                                float startY,
                                                float endX,
                                                float endY,
                                                int red,
                                                int green,
                                                int blue,
                                                float scale,
                                                float thicknessMultiplier,
                                                float alphaMultiplier,
                                                float time) {
        final int segments = 18;

        float dxFull = endX - startX;
        float dyFull = endY - startY;
        float len = Mth.sqrt(dxFull * dxFull + dyFull * dyFull);
        if (len < 0.0001F) {
            return;
        }

        float nx = -dyFull / len;
        float ny = dxFull / len;


        for (int i = 0; i < segments - 1; i++) {
            float t0 = i / (float) (segments - 1);
            float t1 = (i + 1) / (float) (segments - 1);

            float x0 = Mth.lerp(t0, startX, endX);
            float y0 = Mth.lerp(t0, startY, endY);

            float x1 = Mth.lerp(t1, startX, endX);
            float y1 = Mth.lerp(t1, startY, endY);

            float thickness0 = Mth.lerp(t0, scale * 0.28F, scale * 0.08F) * thicknessMultiplier;
            float thickness1 = Mth.lerp(t1, scale * 0.28F, scale * 0.08F) * thicknessMultiplier;

            float alpha0 = (0.45F + (1.0F - t0) * 0.55F) * alphaMultiplier;
            float alpha1 = (0.45F + (1.0F - t1) * 0.55F) * alphaMultiplier;

            int a0 = Mth.clamp(Math.round(alpha0 * 255.0F), 0, 255);
            int a1 = Mth.clamp(Math.round(alpha1 * 255.0F), 0, 255);

            float l0x = x0 - nx * thickness0;
            float l0y = y0 - ny * thickness0;
            float r0x = x0 + nx * thickness0;
            float r0y = y0 + ny * thickness0;

            float l1x = x1 - nx * thickness1;
            float l1y = y1 - ny * thickness1;
            float r1x = x1 + nx * thickness1;
            float r1y = y1 + ny * thickness1;

            if (allOutside(previewX, previewY, previewWidth, previewHeight, l0x, l0y, r0x, r0y, l1x, l1y, r1x, r1y)) {
                continue;
            }

            float u0 = t0 * 2.0F + time * 0.01F;
            float u1 = t1 * 2.0F + time * 0.01F;

            vertices.add(new RibbonVertex(l0x, l0y, u0, 1.0F, a0 << 24 | red << 16 | green << 8 | blue));
            vertices.add(new RibbonVertex(l1x, l1y, u1, 1.0F, a1 << 24 | red << 16 | green << 8 | blue));
            vertices.add(new RibbonVertex(r1x, r1y, u1, 0.0F, a1 << 24 | red << 16 | green << 8 | blue));
            vertices.add(new RibbonVertex(r0x, r0y, u0, 0.0F, a0 << 24 | red << 16 | green << 8 | blue));
        }

    }

    private static boolean allOutside(int x, int y, int width, int height,
                                      float ax, float ay,
                                      float bx, float by,
                                      float cx, float cy,
                                      float dx, float dy) {
        return outside(ax, ay, x, y, width, height)
                && outside(bx, by, x, y, width, height)
                && outside(cx, cy, x, y, width, height)
                && outside(dx, dy, x, y, width, height);
    }

    private static boolean outside(float px, float py, int x, int y, int width, int height) {
        return px < x + 1 || px > x + width - 1 || py < y + 1 || py > y + height - 1;
    }

    private record RibbonVertex(float x, float y, float u, float v, int color) {}

    private record RibbonState(Matrix3x2f pose, List<RibbonVertex> vertices, TextureSetup textureSetup,
                               ScreenRectangle scissorArea) implements GuiElementRenderState {
        @Override
        public RenderPipeline pipeline() {
            return RIBBON_PIPELINE;
        }

        @Override
        public ScreenRectangle bounds() {
            return scissorArea;
        }

        @Override
        public void buildVertices(VertexConsumer output) {
            for (RibbonVertex vertex : vertices) {
                output.addVertexWith2DPose(pose, vertex.x(), vertex.y()).setUv(vertex.u(), vertex.v()).setColor(vertex.color());
            }
        }
    }

    private static float getTime(float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            return mc.level.getGameTime() + partialTicks;
        }
        return (Util.getMillis() % 100000L) / 50.0F;
    }
}