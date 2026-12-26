package com.denfop.events.client;

import com.denfop.Constants;
import com.denfop.api.space.colonies.enums.EnumProblems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraft.client.gui.GuiComponent;
import com.denfop.api.space.*;
import com.denfop.api.space.fakebody.IFakeBody;
import com.denfop.blockentity.mechanism.TileEntityHologramSpace;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderLevelStageEvent;

import java.util.*;

import static com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX;

public class SolarSystemRenderer {
    private static final double TOOLTIP_RANGE = 24.0;
    private static Vec3 pickOrigin, pickDirection;
    private static double pickNearest;
    private static TileEntityHologramSpace pickedTile;
    private static IBody pickedBody;

    public static void clearTooltip() {
        pickOrigin = null;
        pickDirection = null;
        pickedTile = null;
        pickedBody = null;
    }

    public static void resetTooltip() {
        clearTooltip();
        cachedTooltipBody = null;
        cachedTooltipData = null;
        cachedTooltipLines = List.of();
    }

    public static void beginTooltipFrame(RenderLevelStageEvent event) {
        clearTooltip();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || mc.options.hideGui)
            return;
        pickOrigin = event.getCamera().getPosition();
        var look = event.getCamera().getLookVector();
        pickDirection = new Vec3(look.x(), look.y(), look.z()).normalize();
        pickNearest = TOOLTIP_RANGE;
    }

    private static void considerBody(TileEntityHologramSpace te, IBody body, double x, double y, double z,
            double diameter) {
        if (pickOrigin == null || body == null || !(diameter > 0))
            return;

        double radius = Math.max(.018, diameter * .8660254);
        double dx = te.getPos().getX() + .5 + x - pickOrigin.x;
        double dy = te.getPos().getY() + 1.0 + y - pickOrigin.y;
        double dz = te.getPos().getZ() + .5 + z - pickOrigin.z;
        double along = dx * pickDirection.x + dy * pickDirection.y + dz * pickDirection.z;
        double perpendicular = dx * dx + dy * dy + dz * dz - along * along;
        double delta = radius * radius - perpendicular;
        if (delta < 0 || along + radius < 0)
            return;
        double distance = Math.max(0, along - Math.sqrt(delta));
        if (distance < pickNearest) {
            pickNearest = distance;
            pickedTile = te;
            pickedBody = body;
        }
    }

    private void considerBody(TileEntityHologramSpace te, IBody body) {
        considerBody(te, body, body.getRotationTimeX(time), .5, body.getRotationTimeZ(time), body.getSize());
    }

    private static String text(String key, Object... args) {
        return Component.translatable("iu.hologram.tooltip." + key, args).getString();
    }

    private static String ratio(CompoundTag data, String value, String maximum) {
        return data.getInt(value) + " / " + data.getInt(maximum);
    }

    private record TooltipLine(String text, int color, EnumProblems icon) {}

    private static void line(List<TooltipLine> lines, String text, int color) {
        lines.add(new TooltipLine(text, color, null));
    }

    private static String percent(double value) {
        return String.format(Locale.ROOT, "%.1f%%", value);
    }

    private static List<TooltipLine> tooltipLines(IBody body, CompoundTag data, boolean shift) {
        List<TooltipLine> lines = new ArrayList<>();
        line(lines, Component.translatable("iu.body." + body.getName()).getString(), 0x70E6FF);
        if (!shift) {
            line(lines, text("shift"), 0xA0B5C7);
            return lines;
        }
        line(lines, text("temperature", body.getTemperature()), 0xDFEAF1);
        if (body instanceof IStar) {
            line(lines, text("star"), 0xFFD38A);
            return lines;
        }
        if (body instanceof IAsteroid)
            line(lines, text("belt"), 0xA0B5C7);
        if (data == null) {
            line(lines, text("no_data"), 0xFFCA7A);
            return lines;
        }
        line(lines, text("research", percent(data.getDouble("research"))), 0x70E6AE);
        if (data.getBoolean("colony")) {
            line(lines, text("colony") + "  •  " + text("level", data.getInt("level")), 0xF9D777);
            line(lines, text("population", data.getInt("population")), 0xDFEAF1);
            line(lines, text("experience", ratio(data, "experience", "maxExperience")), 0xA9C9E3);
            line(lines, text("energy", ratio(data, "energy", "maxEnergy")), 0xF7DB77);
            line(lines, text("oxygen", ratio(data, "oxygen", "maxOxygen")), 0x70D5FF);
            line(lines, text("food", ratio(data, "food", "maxFood")), 0xF4BC7B);
            line(lines, text("protection", ratio(data, "protection", "maxProtection")), 0xADC2F7);
            int mask = data.getInt("problems");
            if (mask == 0)
                line(lines, text("stable"), 0x70E6AE);
            else {
                line(lines, text("problems"), 0xFF8B8B);
                for (EnumProblems problem : EnumProblems.values()) {
                    if ((mask & (1 << problem.ordinal())) != 0) {
                        lines.add(new TooltipLine(text(problem.name().toLowerCase(Locale.ROOT) + "_problem"),
                                0xFFAC91, problem));
                    }
                }
            }
        } else
            line(lines, text("no_colony"), 0xA0B5C7);
        if (data.getBoolean("mission")) {
            line(lines, text("mission", text(data.getBoolean("outbound") ? "outbound" : "return")) + "  "
                    + percent(data.getDouble("progress") * 100D), 0x70E6FF);
            int seconds = Math.max(0, data.getInt("remaining"));
            line(lines, text("remaining", String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60,
                    seconds % 60)), 0xDFEAF1);
        }
        return lines;
    }

    private static IBody cachedTooltipBody;
    private static CompoundTag cachedTooltipData;
    private static boolean cachedTooltipShift;
    private static net.minecraft.locale.Language cachedTooltipLanguage;
    private static List<TooltipLine> cachedTooltipLines = List.of();
    private static final ResourceLocation TOOLTIP_ICONS = new ResourceLocation(Constants.MOD_ID, "textures/gui/gui_space_icons.png");

    public static void renderHologramTooltip(PoseStack graphics) {
        Minecraft mc = Minecraft.getInstance();
        IBody body = pickedBody;
        TileEntityHologramSpace tile = pickedTile;
        Vec3 origin = pickOrigin, direction = pickDirection;
        double nearest = pickNearest;
        clearTooltip();
        if (body == null || tile == null || tile.isRemoved() || mc.player == null || mc.level == null
                || tile.getLevel() != mc.level || mc.screen != null || mc.options.hideGui)
            return;
        if (origin == null || direction == null)
            return;
        var hit = mc.level.clip(new ClipContext(origin, origin.add(direction.scale(nearest)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                && origin.distanceTo(hit.getLocation()) + .001 < nearest)
            return;
        boolean shift = Screen.hasShiftDown();
        CompoundTag data = shift ? tile.getHologramTooltip(body.getName()) : null;
        net.minecraft.locale.Language language = net.minecraft.locale.Language.getInstance();
        if (body != cachedTooltipBody || data != cachedTooltipData || shift != cachedTooltipShift || !Objects.equals(language,
                cachedTooltipLanguage)) {
            cachedTooltipLines = tooltipLines(body, data, shift);
            cachedTooltipBody = body;
            cachedTooltipData = data;
            cachedTooltipShift = shift;
            cachedTooltipLanguage = language;
        }
        List<TooltipLine> lines = cachedTooltipLines;
        int width = 100;
        for (TooltipLine line : lines)
            width = Math.max(width, mc.font.width(line.text()) + (line.icon() != null ? 19 : 0));
        int screenW = mc.getWindow().getGuiScaledWidth(), screenH = mc.getWindow().getGuiScaledHeight();
        int height = 12 + lines.size() * 12 + (data != null && shift ? 5 : 0);
        float scale = Math.min(1F, Math.min((screenW - 12F) / (width + 12F),(screenH - 12F) / height));
        if (!(scale > 0))
            return;
        int availableW = (int)(screenW / scale), availableH = (int)(screenH / scale);
        int x = Math.max(4, Math.min(availableW / 2 + 16, availableW - width - 10));
        int y = Math.max(4, Math.min(availableH / 2 + 12, availableH - height - 4));
        graphics.pushPose();
        graphics.scale(scale, scale, 1F);
        try {
            GuiComponent.fill(graphics, x - 5, y - 5, x + width + 5, y + height - 5, 0xE90A1825);
            GuiComponent.fill(graphics, x - 5, y - 5, x + width + 5, y - 4, 0xFF58CDE7);
            int rowY = y;
            for (TooltipLine line : lines) {
                int textX = x;
                if (line.icon() != null) {
                    EnumProblems icon = line.icon();
                    RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
                    RenderSystem.setShaderTexture(0, TOOLTIP_ICONS);
                    graphics.pushPose();
                    graphics.translate(x, rowY, 0);
                    graphics.scale(.6F, .6F, 1F);
                    GuiComponent.blit(graphics, 0, 0, icon.getX(), icon.getY(), icon.getWidth(), icon.getHeight(),
                            256, 256);
                    graphics.popPose();
                    textX += 19;
                }
                mc.font.drawShadow(graphics, line.text(), textX, rowY,(0xFF000000 | line.color()));
                rowY += 12;
            }
            if (shift && data != null) {
                int bar = (int) Math.round(width * Math.max(0, Math.min(100, data.getDouble("research"))) / 100D);
                GuiComponent.fill(graphics, x, rowY + 1, x + width, rowY + 4, 0xFF2C4254);
                if (bar > 0)
                    GuiComponent.fill(graphics, x, rowY + 1, x + bar, rowY + 4, 0xFF51D4A0);
            }
        } finally {
            graphics.popPose();
        }
    }

    public static final ResourceLocation SATURN_RING_TEXTURE = new ResourceLocation(
            Constants.MOD_ID,
            "textures/planet/saturn_ring" +
            ".png"
    );

    static Map<IBody, Map<IBody, Float[]>> trajectories = new HashMap<>();
    static Random random = new Random(42);
    private final ISystem system;
    boolean writeData = false;
    IStar star;
    List<IPlanet> planets;
    List<ISatellite> satellites = new ArrayList<>();
    private Minecraft minecraft = Minecraft.getInstance();
    private float time;
    private List<IAsteroid> asteroids;

    public SolarSystemRenderer(int indexSystem) {
        this.system = SpaceNet.instance.getSystem().get(indexSystem % SpaceNet.instance.getSystem().size());
    }

    public static void renderParabolicTrajectory(PoseStack poseStack, RenderLevelStageEvent event, float time,
            IBody planets, IBody planets1, float progress, ItemStack item) {
        float x1 = (float) planets.getRotationTimeX(time);
        float z1 = (float) planets.getRotationTimeZ(time);
        float x2 = (float) planets1.getRotationTimeX(time);
        float z2 = (float) planets1.getRotationTimeZ(time);
        float y1 = 0.5F, y2 = 0.5F;
        if (planets instanceof IAsteroid && !((IAsteroid) planets).getMiniAsteroid().isEmpty()) {
            IAsteroid asteroid = (IAsteroid) planets;
            float currentAngle =
                    asteroid.getMiniAsteroid().get(0).getY() + asteroid.getMiniAsteroid().get(0).getRotationSpeed() * time;
            x1 = beltRadius(asteroid, 0) * (float) Math.cos(currentAngle);
            z1 = beltRadius(asteroid, 0) * (float) Math.sin(currentAngle);
            y1 = beltHeight(asteroid, 0);
        }
        if (planets1 instanceof IAsteroid && !((IAsteroid) planets1).getMiniAsteroid().isEmpty()) {
            IAsteroid asteroid = (IAsteroid) planets1;
            float currentAngle =
                    asteroid.getMiniAsteroid().get(0).getY() + asteroid.getMiniAsteroid().get(0).getRotationSpeed() * time;
            x2 = beltRadius(asteroid, 0) * (float) Math.cos(currentAngle);
            z2 = beltRadius(asteroid, 0) * (float) Math.sin(currentAngle);
            y2 = beltHeight(asteroid, 0);
        }
        float centerY = -0.2F;
        int steps = 400;
        final float finalX = x1;
        final float finalZ = z1;
        final float finalX1 = x2;
        final float finalZ1 = z2;
        Float[] trajectory = calculateTrajectory(finalX, y1, finalZ,
                finalX1, y2, finalZ1, centerY, steps
        );
        poseStack.pushPose();

        Matrix4f matrix = poseStack.last().pose();

        Matrix3f matrix3f = poseStack.last().normal();
        VertexConsumer p_109623_ = Minecraft.getInstance()
                .renderBuffers()
                .bufferSource()
                .getBuffer(RenderType.lines());
        RenderSystem.disableTexture();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder buffer = tessellator.getBuilder();

        RenderSystem.lineWidth(2);
        for (int i = 0; i < steps; i++) {
            float x = trajectory[i * 3];
            float y = trajectory[i * 3 + 1];
            float z = trajectory[i * 3 + 2];
            float color = 0;
            if (progress * steps >= i) {
                color = 1;
            }
            if (color != 0)
                p_109623_.vertex(matrix, x, y, z).color(0, color, 0, 1f).normal(matrix3f, 1, 0, 0).endVertex();
            else
                p_109623_.vertex(matrix, x, y, z).color(0, 0, 0.65f, 1f).normal(matrix3f, 1, 0, 0).endVertex();
        }

        RenderSystem.lineWidth(1);
        RenderSystem.enableTexture();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static Float[] calculateTrajectory(
            float x1,
            float y1,
            float z1,
            float x2,
            float y2,
            float z2,
            float centerY,
            int steps
    ) {
        float centerX = (x1 + x2) / 2.0F;
        float centerZ = (z1 + z2) / 2.0F;

        float arch = Math.min(0.7F, 0.125F * ((x2 - x1) * (x2 - x1) + (z2 - z1) * (z2 - z1)));
        Float[] trajectory = new Float[steps * 3];

        for (int i = 0; i < steps; i++) {
            float t = (float) i / (steps - 1);
            float x = x1 + t * (x2 - x1);
            float z = z1 + t * (z2 - z1);
            float y = y1 + t * (y2 - y1) + 4F * arch * t * (1F - t);

            trajectory[i * 3] = x;
            trajectory[i * 3 + 1] = y;
            trajectory[i * 3 + 2] = z;
        }
        return trajectory;
    }

    private void renderPlanet(
            PoseStack poseStack, RenderLevelStageEvent event, float radius,
            ResourceLocation texture,
            float x,
            float y,
            float z,
            float rotation,
            float rotationAngle
    ) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Vector3f.YP.rotationDegrees(rotation));
        poseStack.mulPose(Vector3f.ZP.rotationDegrees(rotationAngle));
        RenderSystem.setShaderColor(1, 1, 1, 1);
        ScreenIndustrialUpgrade.bindTexture(texture);
        Tesselator tessellator = Tesselator.getInstance();
        final BufferBuilder buffer = tessellator.getBuilder();

        renderCube(poseStack, buffer, radius);
        poseStack.popPose();
    }

    private void renderRings(PoseStack poseStack, RenderLevelStageEvent event, float diameter, ResourceLocation texture,
            float x, float y, float z, boolean horizontal) {
        if (!(diameter > 0F))
            return;
        poseStack.pushPose();
        try {
            poseStack.translate(x, y, z);
            poseStack.mulPose(Vector3f.ZP.rotationDegrees(horizontal ? 26F : 98F));
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableCull();
            RenderSystem.disableBlend();
            BufferBuilder buffer = Tesselator.getInstance().getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f matrix = poseStack.last().pose();

            for (int band = 0; band < RING_INNER.length; band++) {
                float inner = diameter * RING_INNER[band];
                float outer = diameter * RING_OUTER[band];
                float shade = RING_SHADE[band];
                float r = (horizontal ? .87F : .59F) * shade;
                float g = (horizontal ? .76F : .73F) * shade;
                float b = (horizontal ? .59F : .79F) * shade;
                for (int i = 0; i < RING_SEGMENTS; i++) {
                    ringVertex(buffer, matrix, inner * RING_COS[i], inner * RING_SIN[i], r, g, b);
                    ringVertex(buffer, matrix, outer * RING_COS[i], outer * RING_SIN[i], r, g, b);
                    ringVertex(buffer, matrix, outer * RING_COS[i + 1], outer * RING_SIN[i + 1], r, g, b);
                    ringVertex(buffer, matrix, inner * RING_COS[i + 1], inner * RING_SIN[i + 1], r, g, b);
                }
            }
            Tesselator.getInstance().end();
        } finally {
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            poseStack.popPose();
        }
    }

    private static final int RING_SEGMENTS = 64;
    private static final float[] RING_INNER = {.88F, .99F, 1.10F, 1.27F, 1.40F};
    private static final float[] RING_OUTER = {.975F, 1.085F, 1.23F, 1.385F, 1.52F};
    private static final float[] RING_SHADE = {.68F, .90F, 1F, .79F, .58F};
    private static final float[] RING_COS = new float[RING_SEGMENTS + 1],
            RING_SIN = new float[RING_SEGMENTS + 1];
    static {
        for (int i = 0; i <= RING_SEGMENTS; i++) {
            double theta = i * Math.PI * 2D / RING_SEGMENTS;
            RING_COS[i] = (float) Math.cos(theta);
            RING_SIN[i] = (float) Math.sin(theta);
        }
    }

    private static void ringVertex(BufferBuilder buffer, Matrix4f matrix, float x, float z, float r, float g,
            float b) {
        buffer.vertex(matrix, x, 0F, z).color(r, g, b, 1F).endVertex();
    }

    private void renderCube(PoseStack poseStack, BufferBuilder buffer, float radius) {
        float halfSize = radius / 2.0f;
        Matrix4f matrix = poseStack.last().pose();
        poseStack.pushPose();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();

        buffer.begin(VertexFormat.Mode.QUADS, POSITION_TEX);

        buffer.vertex(matrix, -halfSize, -halfSize, -halfSize).uv(0.0F, 0.0F).endVertex();
        buffer.vertex(matrix, halfSize, -halfSize, -halfSize).uv(1.0F, 0.0F).endVertex();
        buffer.vertex(matrix, halfSize, halfSize, -halfSize).uv(1.0F, 1.0F).endVertex();
        buffer.vertex(matrix, -halfSize, halfSize, -halfSize).uv(0.0F, 1.0F).endVertex();

        buffer.vertex(matrix, -halfSize, -halfSize, halfSize).uv(0.0F, 0.0F).endVertex();
        buffer.vertex(matrix, halfSize, -halfSize, halfSize).uv(1.0F, 0.0F).endVertex();
        buffer.vertex(matrix, halfSize, halfSize, halfSize).uv(1.0F, 1.0F).endVertex();
        buffer.vertex(matrix, -halfSize, halfSize, halfSize).uv(0.0F, 1.0F).endVertex();

        buffer.vertex(matrix, -halfSize, -halfSize, halfSize).uv(0.0F, 0.0F).endVertex();
        buffer.vertex(matrix, -halfSize, -halfSize, -halfSize).uv(1.0F, 0.0F).endVertex();
        buffer.vertex(matrix, -halfSize, halfSize, -halfSize).uv(1.0F, 1.0F).endVertex();
        buffer.vertex(matrix, -halfSize, halfSize, halfSize).uv(0.0F, 1.0F).endVertex();

        buffer.vertex(matrix, halfSize, -halfSize, halfSize).uv(0.0F, 0.0F).endVertex();
        buffer.vertex(matrix, halfSize, -halfSize, -halfSize).uv(1.0F, 0.0F).endVertex();
        buffer.vertex(matrix, halfSize, halfSize, -halfSize).uv(1.0F, 1.0F).endVertex();
        buffer.vertex(matrix, halfSize, halfSize, halfSize).uv(0.0F, 1.0F).endVertex();

        buffer.vertex(matrix, -halfSize, halfSize, -halfSize).uv(0.0F, 0.0F).endVertex();
        buffer.vertex(matrix, halfSize, halfSize, -halfSize).uv(1.0F, 0.0F).endVertex();
        buffer.vertex(matrix, halfSize, halfSize, halfSize).uv(1.0F, 1.0F).endVertex();
        buffer.vertex(matrix, -halfSize, halfSize, halfSize).uv(0.0F, 1.0F).endVertex();

        buffer.vertex(matrix, -halfSize, -halfSize, -halfSize).uv(0.0F, 0.0F).endVertex();
        buffer.vertex(matrix, halfSize, -halfSize, -halfSize).uv(1.0F, 0.0F).endVertex();
        buffer.vertex(matrix, halfSize, -halfSize, halfSize).uv(1.0F, 1.0F).endVertex();
        buffer.vertex(matrix, -halfSize, -halfSize, halfSize).uv(0.0F, 1.0F).endVertex();

        Tesselator.getInstance().end();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    public void writeDataInfo() {
        beltVisuals.clear();
        if (!system.getStarList().isEmpty()) {
            this.star = system.getStarList().get(0);
            this.planets = star.getPlanetList();
            this.planets.forEach(planets -> satellites.addAll(planets.getSatelliteList()));
            this.asteroids = star.getAsteroidList();
        } else {
            star = null;
            this.planets = Collections.emptyList();
            this.satellites = Collections.emptyList();
            this.asteroids = Collections.emptyList();
        }
        writeData = true;
        time = (float)(75 * random.nextDouble());
    }

    public void render(final TileEntityHologramSpace te, RenderLevelStageEvent event) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(te.getPos().getX() + 0.5f, te.getPos().getY() + 1,
                te.getPos().getZ() + 0.5f
        );
        if (!Minecraft.getInstance().isPaused()) {
            time += 0.00025f;
        }
        poseStack.scale(1, 1, 1);
        if (!writeData) {
            writeDataInfo();
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        if (star == null) {
            poseStack.popPose();
            return;
        }
        for (IFakeBody fakeBody : te.fakeBodyList) {
            IBody body = SpaceNet.instance.getBodyFromName(fakeBody.getBody());
            if (body == null || !body.getSystem().equals(system))
                continue;
            if (fakeBody.getTimerTo().canWork()) {
                renderParabolicTrajectory(poseStack, event,
                        time,
                        SpaceInit.earth,
                        SpaceNet.instance.getBodyFromName(fakeBody.getBody()),
                        (float) fakeBody.getTimerTo().getProgressBar(),
                        fakeBody.getRover().getItemStack()
                );
            } else {
                renderParabolicTrajectory(poseStack, event,
                        time,
                        SpaceNet.instance.getBodyFromName(fakeBody.getBody()),
                        SpaceInit.earth,
                        (float) fakeBody.getTimerFrom().getProgressBar(),
                        fakeBody.getRover().getItemStack()
                );
            }
        }
        considerBody(te, star);
        renderPlanet(poseStack, event,(float) star.getSize(), star.getLocation(),(float) star.getRotationTimeX(time),
                0.5F,
                (float) star.getRotationTimeZ(time),(float) star.getRotation(time), star.getRotationAngle()
        );

        this.planets.forEach(planets -> {
            considerBody(te, planets);
            renderPlanet(poseStack, event,(float) planets.getSize(), planets.getLocation(),(float) planets.getRotationTimeX(time),
                    0.5F,
                    (float) planets.getRotationTimeZ(time),(float) planets.getRotation(time), planets.getRotationAngle()
            );
            if (planets.getRing() != null) {
                renderRings(poseStack, event,(float) planets.getSize(), SATURN_RING_TEXTURE,(float) planets.getRotationTimeX(time),
                        0.5F,
                        (float) planets.getRotationTimeZ(time), planets.getRing() == EnumRing.HORIZONTAL
                );
            }
        });
        this.satellites.forEach(planets -> {
            considerBody(te, planets);
            renderPlanet(poseStack, event,(float) planets.getSize(), planets.getLocation(),(float) planets.getRotationTimeX(time),
                    0.5F,
                    (float) planets.getRotationTimeZ(time),(float) planets.getRotation(time), planets.getRotationAngle()
            );
        }
        );
        for (IAsteroid belt : asteroids)
            renderAsteroidBatch(poseStack, te, belt);
        poseStack.popPose();
    }

    private final Map<IAsteroid, BeltVisual> beltVisuals = new IdentityHashMap<>();

    private static double beltRandom(IAsteroid belt, int index, int channel) {
        long z = (long) belt.getName().hashCode() * 0x9E3779B97F4A7C15L
                + (index * 4L + channel + 1L) * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return ((z ^ (z >>> 31)) >>> 11) * 0x1.0p-53;
    }

    private static double beltCenter(IAsteroid belt) {
        return Math.max(0D,(belt.getMinDistance() + belt.getMaxDistance()) * .5D);
    }

    private static double beltWidth(IAsteroid belt) {
        double center = beltCenter(belt);
        return Math.min(center * .45D, Math.max(Math.abs(belt.getMaxDistance() - belt.getMinDistance()) * 1.3D,
                center * .12D));
    }

    private static float beltRadius(IAsteroid belt, int index) {
        double theta = beltRandom(belt, index, 1) * 2D * Math.PI;
        return (float)(beltCenter(belt) + beltWidth(belt) * Math.sqrt(beltRandom(belt, index, 0)) * Math.cos(theta));
    }

    private static float beltHeight(IAsteroid belt, int index) {
        double theta = beltRandom(belt, index, 1) * 2D * Math.PI;
        double halfHeight = Math.min(.24D, beltWidth(belt) * .82D);
        return (float)(.5D + halfHeight * Math.sqrt(beltRandom(belt, index, 0)) * Math.sin(theta));
    }

    private static final class BeltVisual {
        final int originalCount, count;
        final float[] radius, height, angle, speed, size, aspect;

        BeltVisual(IAsteroid belt) {
            List<MiniAsteroid> source = belt.getMiniAsteroid();
            originalCount = source.size();
            count = originalCount + Math.min(originalCount, 500);
            radius = new float[count];
            height = new float[count];
            angle = new float[count];
            speed = new float[count];
            size = new float[count];
            aspect = new float[count];
            for (int i = 0; i < count; i++) {
                MiniAsteroid rock = source.get(i % originalCount);
                radius[i] = beltRadius(belt, i);
                height[i] = beltHeight(belt, i);
                angle[i] = rock.getY() + (i >= originalCount ? (float)(Math.PI * 2D * beltRandom(belt, i, 2))
                        : 0F);
                speed[i] = rock.getRotationSpeed();
                size[i] = rock.getSize() * (1.35F + .55F * (float) beltRandom(belt, i, 3));
                aspect[i] = .65F + .7F * (float) beltRandom(belt, i, 2);
            }
        }
    }

    private static final int[] ROCK_TRIANGLES = {0, 2, 4, 4, 2, 1, 1, 2, 5, 5, 2, 0, 0, 4, 3, 4, 1, 3, 1, 5,
                3, 5, 0, 3};

    private static void rockVertex(BufferBuilder buffer, Matrix4f matrix, int corner,
            float x, float y, float z, float rx, float ry, float rz, float u, float v) {
        float vx = x + (corner == 0 ? rx : corner == 1 ? -rx : 0F);
        float vy = y + (corner == 2 ? ry : corner == 3 ? -ry : 0F);
        float vz = z + (corner == 4 ? rz : corner == 5 ? -rz : 0F);
        buffer.vertex(matrix, vx, vy, vz).uv(u, v).endVertex();
    }

    private void renderAsteroidBatch(PoseStack poseStack, TileEntityHologramSpace te, IAsteroid belt) {
        if (belt.getMiniAsteroid().isEmpty())
            return;
        BeltVisual visual = beltVisuals.get(belt);
        if (visual == null || visual.originalCount != belt.getMiniAsteroid().size()) {
            visual = new BeltVisual(belt);
            beltVisuals.put(belt, visual);
        }
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        ScreenIndustrialUpgrade.bindTexture(belt.getLocation());
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, POSITION_TEX);
        Matrix4f matrix = poseStack.last().pose();
        try {
            for (int i = 0; i < visual.count; i++) {
                float angle = visual.angle[i] + visual.speed[i] * time;
                float x = visual.radius[i] * (float) Math.cos(angle);
                float z = visual.radius[i] * (float) Math.sin(angle);
                float y = visual.height[i], size = visual.size[i];
                considerBody(te, belt, x, y, z, size * Math.max(1F, visual.aspect[i]));
                float rx = size * .65F, ry = size * .5F * visual.aspect[i],
                        rz = size * .65F / visual.aspect[i];
                for (int j = 0; j < ROCK_TRIANGLES.length; j++) {
                    int uv = j % 3;
                    rockVertex(buffer, matrix, ROCK_TRIANGLES[j], x, y, z, rx, ry, rz, uv == 0 ? .5F : uv == 1
                            ? 0F : 1F, uv == 0 ? 0F : 1F);
                }
            }
            Tesselator.getInstance().end();
        } finally {
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        }
    }
}
