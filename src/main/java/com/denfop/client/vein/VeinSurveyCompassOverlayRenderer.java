package com.denfop.client.vein;

import com.denfop.IUItem;
import com.denfop.api.vein.common.Type;
import com.denfop.api.vein.common.VeinSurveyEntry;
import com.denfop.blocks.FluidName;
import com.denfop.client.vein.VeinSurveyClientCache;
import com.denfop.utils.Localization;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import com.denfop.client.vein.VeinGuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import com.mojang.math.Matrix4f;

import java.util.List;
import java.util.Locale;

public final class VeinSurveyCompassOverlayRenderer {
    private static final int HUD_BG = 0xD00A121A;
    private static final int HUD_BORDER = 0xFF67C8EE;
    private static final int HUD_BORDER_DARK = 0xFF27485A;
    private static final int HUD_TEXT = 0xFFE5EEF5;
    private static final int HUD_TEXT_DIM = 0xFF9CAFC0;

    private static final int MARKER_MAIN = 0xFF67C8EE;
    private static final int MARKER_SOFT = 0x9974D7F4;
    private static final int MARKER_WHITE = 0xE6F4FCFF;

    private static String followedEntryId = "";

    private VeinSurveyCompassOverlayRenderer() {
    }

    public static boolean toggleFollow(VeinSurveyEntry entry) {
        if (entry == null || entry.getId() == null || entry.getId().isBlank()) {
            return false;
        }
        if (entry.getId().equals(followedEntryId)) {
            followedEntryId = "";
            return false;
        }
        followedEntryId = entry.getId();
        return true;
    }

    public static boolean hasFollowTarget() {
        return getFollowedEntry() != null;
    }

    public static boolean isFollowing(VeinSurveyEntry entry) {
        return entry != null && !followedEntryId.isBlank() && followedEntryId.equals(entry.getId());
    }

    public static void clear() {
        followedEntryId = "";
    }

    private static VeinSurveyEntry getFollowedEntry() {
        if (followedEntryId.isBlank())
            return null;
        List<VeinSurveyEntry> entries = VeinSurveyClientCache.entries();
        for (VeinSurveyEntry entry : entries) {
            if (followedEntryId.equals(entry.getId()))
                return entry;
        }
        followedEntryId = "";
        return null;
    }

    public static void render(VeinGuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null)
            return;
        if (!net.minecraft.world.level.Level.OVERWORLD.equals(minecraft.level.dimension())) {
            clear();
            return;
        }
        if (minecraft.options.hideGui)
            return;

        VeinSurveyEntry followed = getFollowedEntry();
        if (followed == null)
            return;

        MarkerTarget target = resolveMarkerTarget(minecraft, followed);
        if (target == null)
            return;

        int panelW = 238;
        int panelH = 55;
        int x = (graphics.guiWidth() - panelW) / 2;
        int y = 8;

        graphics.fill(x, y, x + panelW, y + panelH, HUD_BG);
        graphics.fill(x, y, x + panelW, y + 1, HUD_BORDER);
        graphics.fill(x, y + panelH - 1, x + panelW, y + panelH, HUD_BORDER_DARK);
        graphics.fill(x, y, x + 1, y + panelH, HUD_BORDER);
        graphics.fill(x + panelW - 1, y, x + panelW, y + panelH, HUD_BORDER_DARK);

        double dx = target.x() - minecraft.player.getX();
        double dy = target.y() - minecraft.player.getY();
        double dz = target.z() - minecraft.player.getZ();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        float angleToTarget = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
        float relativeYaw = Mth.wrapDegrees(angleToTarget - minecraft.player.getYRot());

        int cx = x + 18;
        int cy = y + 22;
        drawCompassBackground(graphics, cx, cy);
        drawCompassNeedle(graphics, cx, cy, relativeYaw);

        String name = displayName(followed);
        String dist = Localization.translate("screen.industrialupgrade.quarry_vein.compass.distance",
                String.format(Locale.ROOT, "%.1f", distance));
        graphics.drawString(minecraft.font, trim(name, 176), x + 38, y + 11, HUD_TEXT, false);
        graphics.drawString(minecraft.font, dist, x + 38, y + 25, HUD_TEXT_DIM, false);
        graphics.drawString(minecraft.font, trim(Localization.translate(
                "screen.industrialupgrade.quarry_vein.compass.reset_hint"), panelW - 12),
                x + 6, y + 42, HUD_TEXT_DIM, false);
    }

    public static void renderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS)
            return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null)
            return;
        if (!net.minecraft.world.level.Level.OVERWORLD.equals(minecraft.level.dimension())) {
            clear();
            return;
        }
        if (minecraft.options.hideGui)
            return;

        VeinSurveyEntry followed = getFollowedEntry();
        if (followed == null)
            return;

        MarkerTarget target = resolveMarkerTarget(minecraft, followed);
        if (target == null)
            return;

        Camera camera = event.getCamera();
        Vec3 cameraPos = camera.getPosition();
        float partialTick = event.getPartialTick();
        float pulse = 0.5F + 0.5F * Mth.sin((minecraft.level.getGameTime() + partialTick) * 0.18F);

        float beamHalf = 0.045F + pulse * 0.018F;
        float crossHalf = 0.28F + pulse * 0.10F;
        float baseY = (float) target.y();
        float topY = baseY + 1.15F + pulse * 0.20F;
        float cx = (float) target.x();
        float cz = (float) target.z();

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        Matrix4f matrix = poseStack.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        drawVerticalBeam(matrix, cx, baseY, cz, beamHalf, topY, MARKER_SOFT);
        drawGroundCross(matrix, cx, baseY + 0.02F, cz, crossHalf, 0.032F, MARKER_MAIN);
        drawDiamond(matrix, cx, topY + 0.08F, cz, 0.10F + pulse * 0.03F, MARKER_WHITE);

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static MarkerTarget resolveMarkerTarget(Minecraft minecraft, VeinSurveyEntry entry) {
        int blockX = entry.getBlockX();
        int blockZ = entry.getBlockZ();
        int targetY = minecraft.player.blockPosition().getY();
        if (minecraft.level != null) {
            net.minecraft.core.BlockPos probe = new net.minecraft.core.BlockPos(
                    blockX, minecraft.player.blockPosition().getY(), blockZ);
            if (minecraft.level.hasChunkAt(probe)) {
                targetY = minecraft.level.getHeight(Heightmap.Types.WORLD_SURFACE, blockX, blockZ);
            }
        }
        return new MarkerTarget(blockX + 0.5D, targetY, blockZ + 0.5D);
    }

    private static String displayName(VeinSurveyEntry entry) {
        if (entry == null)
            return Localization.translate("screen.industrialupgrade.quarry_vein.compass.deposit");
        try {
            Type type = entry.getType();
            int meta = Math.max(0, entry.getMeta());
            String localized = switch (type) {
                case OIL -> Localization.oilName(meta);
                case GAS -> cleanName(Localization.translate(
                        FluidName.fluidgas.getInstance().get().getFluidType().getDescriptionId()));
                case VEIN -> cleanName(Localization.translate(new ItemStack(
                        entry.isOldMineral()
                        ? IUItem.heavyore.getItem(meta)
                        : IUItem.mineral.getItem(meta), 1).getDescriptionId()));
                case EMPTY -> Localization.translate("screen.industrialupgrade.quarry_vein.compass.empty");
            };
            if (localized != null && !localized.isBlank() && !isGenericName(localized, type)) {
                return localized;
            }
        } catch (RuntimeException ignored) {
        }

        String label = cleanName(entry.getLabel());
        return label.isBlank() ? Localization.translate("screen.industrialupgrade.quarry_vein.compass.deposit")
                : label;
    }

    private static boolean isGenericName(String name, Type type) {
        String normalized = cleanName(name).toLowerCase(Locale.ROOT);
        return normalized.equals(type.name().toLowerCase(Locale.ROOT))
                || normalized.equals("oil") || normalized.equals("gas") || normalized.equals("vein")
                || normalized.equals("нафта") || normalized.equals("газ") || normalized.equals("жила");
    }

    private static String cleanName(String value) {
        if (value == null)
            return "";
        return value
                .replaceAll("\\s{2,}", " ").trim();
    }

    private static String trim(String value, int pixels) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.font.plainSubstrByWidth(value, pixels);
    }

    private static void drawCompassBackground(VeinGuiGraphics graphics, int cx, int cy) {
        graphics.fill(cx - 10, cy - 10, cx + 11, cy + 11, 0x40202F3D);
        graphics.fill(cx - 1, cy - 9, cx + 1, cy - 6, 0xFFFFFFFF);
        graphics.fill(cx - 1, cy + 6, cx + 1, cy + 9, 0xFF4A9EC0);
        graphics.fill(cx - 9, cy - 1, cx - 6, cy + 1, 0xFF4A9EC0);
        graphics.fill(cx + 6, cy - 1, cx + 9, cy + 1, 0xFF4A9EC0);
        graphics.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF);
    }

    private static void drawCompassNeedle(VeinGuiGraphics graphics, int cx, int cy, float relativeYaw) {
        float rad = (float) Math.toRadians(relativeYaw);
        float len = 7.5F;
        int tipX = cx + Math.round(Mth.sin(rad) * len);
        int tipY = cy - Math.round(Mth.cos(rad) * len);
        int tailX = cx - Math.round(Mth.sin(rad) * 4.0F);
        int tailY = cy + Math.round(Mth.cos(rad) * 4.0F);
        drawPointLine(graphics, tailX, tailY, tipX, tipY, MARKER_MAIN);
        graphics.fill(tipX - 2, tipY - 2, tipX + 3, tipY + 3, MARKER_WHITE);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawPointLine(VeinGuiGraphics graphics, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps <= 0) {
            graphics.fill(x0, y0, x0 + 1, y0 + 1, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            int x = Math.round(Mth.lerp(t, x0, x1));
            int y = Math.round(Mth.lerp(t, y0, y1));
            graphics.fill(x, y, x + 2, y + 2, color);
        }
    }

    private static void drawVerticalBeam(Matrix4f matrix, float cx, float y0, float cz,
            float half, float y1, int color) {
        float zHalf = half * 0.45F;
        float xHalf = half * 0.45F;
        drawQuad(matrix, cx - half, y0, cz - zHalf, cx + half, y1, cz + zHalf, color);
        drawQuad(matrix, cx - xHalf, y0, cz - half, cx + xHalf, y1, cz + half, color);
    }

    private static void drawGroundCross(Matrix4f matrix, float cx, float y, float cz,
            float half, float thickness, int color) {
        drawFlatQuad(matrix, cx - half, y, cz - thickness, cx + half, y, cz + thickness, color);
        drawFlatQuad(matrix, cx - thickness, y, cz - half, cx + thickness, y, cz + half, color);
    }

    private static void drawDiamond(Matrix4f matrix, float cx, float cy, float cz, float radius, int color) {
        int a = (color >>> 24) & 0xFF;
        int r = (color >>> 16) & 0xFF;
        int g = (color >>> 8) & 0xFF;
        int b = color & 0xFF;
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(
                VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        builder.vertex(matrix, cx, cy + radius, cz).color(r, g, b, a).endVertex();
        builder.vertex(matrix, cx - radius, cy, cz).color(r, g, b, 0).endVertex();
        builder.vertex(matrix, cx + radius, cy, cz).color(r, g, b, 0).endVertex();
        builder.vertex(matrix, cx, cy - radius, cz).color(r, g, b, a).endVertex();
        builder.vertex(matrix, cx - radius, cy, cz).color(r, g, b, 0).endVertex();
        builder.vertex(matrix, cx + radius, cy, cz).color(r, g, b, 0).endVertex();
        builder.vertex(matrix, cx, cy, cz + radius).color(r, g, b, a).endVertex();
        builder.vertex(matrix, cx, cy - radius, cz).color(r, g, b, 0).endVertex();
        builder.vertex(matrix, cx, cy + radius, cz).color(r, g, b, 0).endVertex();
        builder.vertex(matrix, cx, cy, cz - radius).color(r, g, b, a).endVertex();
        builder.vertex(matrix, cx, cy - radius, cz).color(r, g, b, 0).endVertex();
        builder.vertex(matrix, cx, cy + radius, cz).color(r, g, b, 0).endVertex();
        BufferUploader.drawWithShader(builder.end());
    }

    private static void drawQuad(Matrix4f matrix, float x0, float y0, float z0,
            float x1, float y1, float z1, int color) {
        int a = (color >>> 24) & 0xFF;
        int r = (color >>> 16) & 0xFF;
        int g = (color >>> 8) & 0xFF;
        int b = color & 0xFF;
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        builder.vertex(matrix, x0, y0, z0).color(r, g, b, a).endVertex();
        builder.vertex(matrix, x0, y1, z0).color(r, g, b, a).endVertex();
        builder.vertex(matrix, x1, y1, z1).color(r, g, b, a).endVertex();
        builder.vertex(matrix, x1, y0, z1).color(r, g, b, a).endVertex();
        BufferUploader.drawWithShader(builder.end());
    }

    private static void drawFlatQuad(Matrix4f matrix, float x0, float y, float z0,
            float x1, float y2, float z1, int color) {
        int a = (color >>> 24) & 0xFF;
        int r = (color >>> 16) & 0xFF;
        int g = (color >>> 8) & 0xFF;
        int b = color & 0xFF;
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        builder.vertex(matrix, x0, y, z0).color(r, g, b, a).endVertex();
        builder.vertex(matrix, x0, y2, z1).color(r, g, b, a).endVertex();
        builder.vertex(matrix, x1, y2, z1).color(r, g, b, a).endVertex();
        builder.vertex(matrix, x1, y, z0).color(r, g, b, a).endVertex();
        BufferUploader.drawWithShader(builder.end());
    }

    private record MarkerTarget(double x, double y, double z) {
    }
}
