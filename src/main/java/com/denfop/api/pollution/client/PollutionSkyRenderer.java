package com.denfop.api.pollution.client;

import com.denfop.render.base.WorldOverlayRenderTypes;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

public final class PollutionSkyRenderer {

    private PollutionSkyRenderer() {
    }

    public static void render(RenderLevelStageEvent.AfterSky event, PollutionVisualData state) {

        if (!state.isActive()) {
            return;
        }

        if (state.getSkyInfluence() <= 0.01F && state.getHorizonHaze() <= 0.01F) {
            return;
        }

        float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float time = (float) (event.getLevelRenderState().gameTime % 240_000L) + partialTick;
        float pulse = PollutionVisualController.getPulse(partialTick);

        int upperColor = state.getSkyColor();
        int smogColor = PollutionVisualColors.lerpColor(state.getFogColor(), state.getSkyColor(), 0.35F + state.getCloudVeil() * 0.25F);
        int lowerColor = PollutionVisualColors.lerpColor(state.getFogColor(), state.getOverlayColor(), 0.25F);

        float upperAlpha = 0.04F + state.getSkyInfluence() * 0.16F;
        float cloudAlpha = 0.03F + state.getCloudVeil() * 0.18F;
        float lowerAlpha = 0.02F + state.getHorizonHaze() * 0.06F;

        WorldOverlayRenderTypes.withView(event.getModelViewMatrix(), () -> {
            BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            drawHorizontalLayer(
                    builder,
                    0.0D,
                    120.0D + Mth.sin(time * 0.02F) * (2.0F + state.getShimmerStrength() * 3.0F),
                    0.0D,
                    420.0F,
                    upperColor,
                    upperAlpha
            );

            drawHorizontalLayer(
                    builder,
                    Mth.sin(time * 0.007F) * 22.0F,
                    142.0D,
                    Mth.cos(time * 0.006F) * 22.0F,
                    520.0F,
                    smogColor,
                    cloudAlpha
            );

            drawHorizontalLayer(
                    builder,
                    0.0D,
                    64.0D,
                    0.0D,
                    300.0F,
                    lowerColor,
                    lowerAlpha
            );

            if (state.getRadiationInfluence() > 0.18F) {
                int anomalyColor = PollutionVisualColors.lerpColor(PollutionVisualColors.RADIATION_SKY, state.getSkyColor(), 0.45F);
                float anomalyAlpha = 0.01F + state.getRadiationInfluence() * 0.08F * (0.85F + 0.15F * pulse);

                drawHorizontalLayer(
                        builder,
                        Mth.cos(time * 0.021F) * 12.0F,
                        176.0D + Mth.sin(time * 0.031F) * 4.0F,
                        Mth.sin(time * 0.018F) * 12.0F,
                        280.0F,
                        anomalyColor,
                        anomalyAlpha
                );
            }
            WorldOverlayRenderTypes.QUADS.draw(builder.buildOrThrow());
        });
    }

    private static void drawHorizontalLayer(BufferBuilder builder, double centerX, double y, double centerZ, float halfSize, int rgb, float alpha) {
        if (alpha <= 0.001F) {
            return;
        }

        int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
        int r = PollutionVisualColors.red(rgb);
        int g = PollutionVisualColors.green(rgb);
        int b = PollutionVisualColors.blue(rgb);

        float minX = (float) (centerX - halfSize);
        float maxX = (float) (centerX + halfSize);
        float minZ = (float) (centerZ - halfSize);
        float maxZ = (float) (centerZ + halfSize);
        float fy = (float) y;

        builder.addVertex(minX, fy, minZ).setColor(r, g, b, a);
        builder.addVertex(minX, fy, maxZ).setColor(r, g, b, a);
        builder.addVertex(maxX, fy, maxZ).setColor(r, g, b, a);
        builder.addVertex(maxX, fy, minZ).setColor(r, g, b, a);
    }
}