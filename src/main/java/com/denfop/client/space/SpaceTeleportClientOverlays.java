package com.denfop.client.space;

import static com.denfop.client.gui.GuiDraw.legacyTextColor;

import com.denfop.Constants;
import com.denfop.client.gui.GuiColorMesh;
import com.denfop.items.space.teleport.SpaceTeleportPhase;
import com.denfop.items.space.teleport.SpaceTeleportReason;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.GuiLayer;

public final class SpaceTeleportClientOverlays {

    private static final GuiLayer OVERLAY =
            (graphics, deltaTracker) -> {
                SpaceTeleportClientState state = SpaceTeleportClientState.INSTANCE;
                if (!state.isActive() && !state.hasFx()) {
                    return;
                }

                int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
                int screenHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();

                if (state.isActive()) {
                    renderHud(graphics, screenWidth, screenHeight, state);
                }

                if (Minecraft.getInstance().screen == null && state.hasFx()) {
                    renderFx(graphics, screenWidth, screenHeight, state);
                }
            };

    private SpaceTeleportClientOverlays() {}

    public static void register(final RegisterGuiLayersEvent event) {
        event.registerAboveAll(
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "space_teleport_overlay"),
                OVERLAY);
    }

    private static void renderHud(
            final GuiGraphicsExtractor graphics,
            final int w,
            final int h,
            final SpaceTeleportClientState state) {
        int panelX = 12;
        int panelY = h - 80;
        int panelW = 252;
        int panelH = 64;

        graphics.fillGradient(
                panelX, panelY, panelX + panelW, panelY + panelH, 0xC0121C2C, 0xD0121824);
        graphics.fill(panelX, panelY, panelX + panelW, panelY + 1, 0xFF47E2FF);

        float chargeRatio =
                state.getMaxCharge() <= 0D
                        ? 0F
                        : (float) (state.getCharge() / state.getMaxCharge());
        boolean warning =
                !state.isItemPresent()
                        || state.getReason() == SpaceTeleportReason.LOW_CHARGE
                        || chargeRatio <= 0.15F
                        || state.getPhase() == SpaceTeleportPhase.RETURN_PREP;

        float circleCx = panelX + 28F;
        float circleCy = panelY + 32F;

        renderCircularChargeBar(graphics, circleCx, circleCy, 18F, 13F, chargeRatio, warning);

        String percent = (int) (Mth.clamp(chargeRatio, 0F, 1F) * 100F) + "%";
        graphics.text(
                Minecraft.getInstance().font,
                percent,
                (int) (circleCx - Minecraft.getInstance().font.width(percent) / 2F),
                (int) (circleCy - 4),
                0xFFE8FCFF,
                false);

        int textX = panelX + 56;

        graphics.text(
                Minecraft.getInstance().font,
                Localization.translate("iu.space.tp.hud.title"),
                textX,
                panelY + 6,
                0xFFFFFFFF,
                false);

        String body =
                state.getBodyName().isEmpty()
                        ? Localization.translate("iu.space.tp.none")
                        : Localization.translate("iu.body." + state.getBodyName());

        graphics.text(
                Minecraft.getInstance().font,
                Localization.translate("iu.space.tp.hud.body") + ": " + body,
                textX,
                panelY + 19,
                0xFFBFE8FF,
                false);

        graphics.text(
                Minecraft.getInstance().font,
                Localization.translate("iu.space.tp.hud.charge")
                        + ": "
                        + ModUtils.getString(state.getCharge())
                        + " EF",
                textX,
                panelY + 31,
                0xFFFFFFFF,
                false);

        String bottomLine;
        int color;
        if (state.getPhase() == SpaceTeleportPhase.RETURN_PREP) {
            bottomLine =
                    Localization.translate("iu.space.tp.hud.return_in")
                            + ": "
                            + formatTicks(state.getCountdownTicks());
            color = 0xFF8E8E;
        } else if (!state.isItemPresent()) {
            bottomLine = Localization.translate("iu.space.tp.reason.item_missing");
            color = 0xFF7070;
        } else if (state.getReason() == SpaceTeleportReason.LOW_CHARGE) {
            bottomLine = Localization.translate("iu.space.tp.reason.low_charge");
            color = 0xFF7070;
        } else {
            bottomLine =
                    Localization.translate("iu.space.tp.hud.critical_in")
                            + ": "
                            + formatTicks(state.getTicksUntilCritical());
            color = state.getTicksUntilCritical() <= 20L * 30L ? 0xFFD560 : 0x8CFF8C;
        }

        graphics.text(
                Minecraft.getInstance().font,
                bottomLine,
                textX,
                panelY + 44,
                legacyTextColor(color),
                false);
        renderHudAccentBars(graphics, panelX + panelW - 58, panelY + 19, warning);
    }

    private static void renderHudAccentBars(
            final GuiGraphicsExtractor graphics, final int x, final int y, final boolean warning) {
        long time = System.currentTimeMillis();
        float pulse = 0.7F + 0.3F * Mth.sin((time % 1600L) / 1600.0F * (float) Math.PI * 2F);
        int color =
                warning
                        ? argb((int) (140 * pulse), 255, 110, 110)
                        : argb((int) (120 * pulse), 90, 230, 255);

        for (int i = 0; i < 4; i++) {
            graphics.fill(x + i * 8, y, x + i * 8 + 4, y + 22, color);
        }
    }

    private static void renderCircularChargeBar(
            final GuiGraphicsExtractor graphics,
            final float cx,
            final float cy,
            final float outerRadius,
            final float innerRadius,
            final float progress,
            final boolean warning) {
        float clamped = Mth.clamp(progress, 0F, 1F);

        drawDonutArc(graphics, cx, cy, innerRadius, outerRadius, -90F, 360F, argb(90, 20, 40, 58));

        drawDonutArc(
                graphics,
                cx,
                cy,
                innerRadius,
                outerRadius,
                -90F,
                360F * clamped,
                warning ? argb(220, 255, 110, 110) : argb(225, 72, 232, 255));

        float pulse =
                0.75F
                        + 0.25F
                                * Mth.sin(
                                        (System.currentTimeMillis() % 1800L)
                                                / 1800.0F
                                                * (float) Math.PI
                                                * 2F);

        drawDonutArc(
                graphics,
                cx,
                cy,
                outerRadius + 1.5F,
                outerRadius + 3.5F,
                -90F,
                360F,
                warning
                        ? argb((int) (46 * pulse), 255, 100, 100)
                        : argb((int) (34 * pulse), 90, 225, 255));

        drawSoftDisc(
                graphics, cx, cy, innerRadius - 2.0F, argb(24, 30, 60, 90), argb(0, 30, 60, 90));
    }

    static void renderScreen(
            final GuiGraphicsExtractor graphics, int w, int h, SpaceTeleportClientState state) {
        renderFx(graphics, w, h, state);
    }

    private static void renderFx(
            final GuiGraphicsExtractor graphics,
            final int w,
            final int h,
            final SpaceTeleportClientState state) {
        graphics.nextStratum();
        TeleportCinematicRenderer.render(graphics, w, h, state);
        graphics.nextStratum();
        var timeline = state.timeline();
        String key =
                TeleportAnimationTimeline.charge(state.getFxType())
                        ? (state.getFxProgress() > .72f ? "dematerialize" : "charge")
                        : TeleportAnimationTimeline.tunnel(state.getFxType())
                                ? (timeline.waiting(TeleportAnimationTimeline.now())
                                        ? "waiting"
                                        : "transit")
                                : "arrival";
        String title =
                net.minecraft.network.chat.Component.translatable("iu.space.tp.v2." + key)
                        .getString();
        String body = state.getFxBodyName();
        if (state.isFxReverse())
            body =
                    net.minecraft.network.chat.Component.translatable("iu.space.tp.v2.return")
                            .getString();
        else if (!body.isEmpty()) {
            String k = "iu.body." + body;
            String value = Localization.translate(k);
            if (!k.equals(value)) body = value;
        }
        if (timeline.emergency())
            title =
                    net.minecraft.network.chat.Component.translatable("iu.space.tp.v2.emergency")
                                    .getString()
                            + " / "
                            + title;
        var font = Minecraft.getInstance().font;
        int bar = Math.min(250, Math.max(20, w - 24));
        int x = (w - bar) / 2, y = Math.max(25, h - 45);
        float[] rgb = TeleportCinematicRenderer.palette(state);
        int color =
                0xFF000000
                        | ((int) (rgb[0] * 255) << 16)
                        | ((int) (rgb[1] * 255) << 8)
                        | (int) (rgb[2] * 255);
        graphics.fill(x - 5, y - 19, x + bar + 5, y + 21, 0xAB07101D);
        graphics.text(
                font, title, (w - font.width(title)) / 2, y - 15, legacyTextColor(0xFFFFFF), false);
        graphics.fill(x, y, x + bar, y + 3, 0x70496178);
        graphics.fill(x, y, x + (int) (bar * state.getFxProgress()), y + 3, color);
        graphics.text(
                font, body, (w - font.width(body)) / 2, y + 9, legacyTextColor(0xD5EDFF), false);
    }

    private static void drawSoftDisc(
            final GuiGraphicsExtractor graphics,
            final float cx,
            final float cy,
            final float radius,
            final int innerColor,
            final int outerColor) {
        int ia = (innerColor >> 24) & 255;
        int ir = (innerColor >> 16) & 255;
        int ig = (innerColor >> 8) & 255;
        int ib = innerColor & 255;

        int oa = (outerColor >> 24) & 255;
        int or = (outerColor >> 16) & 255;
        int og = (outerColor >> 8) & 255;
        int ob = outerColor & 255;

        GuiColorMesh mesh = new GuiColorMesh(VertexFormat.Mode.TRIANGLE_FAN, 66);
        mesh.vertex(cx, cy, argb(ia, ir, ig, ib));

        int segments = 64;
        for (int i = 0; i <= segments; i++) {
            float angle = (float) (Math.PI * 2D * i / segments);
            float x = cx + Mth.cos(angle) * radius;
            float y = cy + Mth.sin(angle) * radius;
            mesh.vertex(x, y, argb(oa, or, og, ob));
        }

        mesh.submit(graphics);
    }

    private static void drawDonutArc(
            final GuiGraphicsExtractor graphics,
            final float cx,
            final float cy,
            final float innerRadius,
            final float outerRadius,
            final float startAngleDeg,
            final float sweepDeg,
            final int color) {
        drawRingArc(graphics, cx, cy, innerRadius, outerRadius, startAngleDeg, sweepDeg, color);
    }

    private static void drawRingArc(
            final GuiGraphicsExtractor graphics,
            final float cx,
            final float cy,
            final float innerRadius,
            final float outerRadius,
            final float startAngleDeg,
            final float sweepDeg,
            final int color) {
        int a = (color >> 24) & 255;
        int r = (color >> 16) & 255;
        int g = (color >> 8) & 255;
        int b = color & 255;

        GuiColorMesh mesh = new GuiColorMesh(VertexFormat.Mode.TRIANGLE_STRIP, 128);

        int segments = Math.max(18, (int) (Math.abs(sweepDeg) / 6f));
        for (int i = 0; i <= segments; i++) {
            float t = i / (float) segments;
            float angle = (float) Math.toRadians(startAngleDeg + sweepDeg * t);
            float cos = Mth.cos(angle);
            float sin = Mth.sin(angle);

            mesh.vertex(cx + cos * outerRadius, cy + sin * outerRadius, argb(a, r, g, b));
            mesh.vertex(cx + cos * innerRadius, cy + sin * innerRadius, argb(a, r, g, b));
        }

        mesh.submit(graphics);
    }

    private static int argb(final int a, final int r, final int g, final int b) {
        return ((a & 255) << 24) | ((r & 255) << 16) | ((g & 255) << 8) | (b & 255);
    }

    private static String formatTicks(final long ticks) {
        long totalSeconds = Math.max(0L, ticks / 20L);
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;

        if (hours > 0L) {
            return String.format("%02d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%02d:%02d", minutes, seconds);
    }
}
