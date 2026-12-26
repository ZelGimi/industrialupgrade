package com.denfop.events;

import com.denfop.Constants;
import com.denfop.api.item.armor.HazmatLike;
import com.denfop.api.pollution.radiation.EnumLevelRadiation;
import com.denfop.api.pollution.radiation.Radiation;
import com.denfop.api.pollution.radiation.RadiationSystem;
import com.denfop.items.ItemCraftingElements;
import com.denfop.sound.EnumSound;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ClientTickHandler {
    private static final ResourceLocation DOSIMETER = new ResourceLocation(Constants.MOD_ID, "textures/gui/gui_dosimeter.png");

    private static final double MIN_ANGLE = -70.6;
    private static final double MAX_ANGLE = 83.7;

    private static final double[] DIAL_ANGLES = {MIN_ANGLE, -41.6, -6.9, 26.0, 60.4, MAX_ANGLE};
    private static LocalPlayer needlePlayer;
    private static Level needleLevel;
    private static long lastNeedleNanos;
    private static double needleAngle;
    private static double needleVelocity;
    private static double needlePhase;

    private static boolean radiationSoundEnabled = true;
    private static boolean radiationSoundChord;
    private static long lastRadiationSoundTick = Long.MIN_VALUE;
    private static int lastRadiationSoundPlayer = Integer.MIN_VALUE;

    public static boolean isRadiationSoundEnabled() {
        return radiationSoundEnabled;
    }

    public static boolean handleRadiationSoundKeys(boolean change, boolean armor) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            radiationSoundChord = false;
            return false;
        }
        if (radiationSoundChord) {
            if (!change && !armor)
                radiationSoundChord = false;
            return true;
        }
        if (change && armor && shouldDisplayRadiationInfo(player)) {
            radiationSoundChord = true;
            radiationSoundEnabled = !radiationSoundEnabled;
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    radiationSoundEnabled ? "iu.radiation.sound.on" : "iu.radiation.sound.off"), true);
            return true;
        }
        return false;
    }

    private static void playRadiationSound(EnumSound sound, float volume) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!radiationSoundEnabled || player == null)
            return;
        long tick = player.level().getGameTime();
        if (lastRadiationSoundPlayer == player.getId() && lastRadiationSoundTick == tick)
            return;
        lastRadiationSoundPlayer = player.getId();
        lastRadiationSoundTick = tick;
        player.playSound(sound.getSoundEvent(), volume, 1F);
    }

    public static void onTickRender1(GuiGraphics pose) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.level.dimension() != Level.OVERWORLD
                || !shouldDisplayRadiationInfo(player)) {
            resetNeedle();
            return;
        }
        Radiation radiation = RadiationSystem.rad_system.getMap().get(player.chunkPosition());
        EnumLevelRadiation level = radiation == null ? EnumLevelRadiation.LOW : radiation.getLevel();
        if (level == null)
            level = EnumLevelRadiation.LOW;
        double value = radiation == null ? 0 : radiation.getRadiation();
        updateRadiationSound(level, player.level().getGameTime());
        double angle = updateNeedle(player, mc.level, getTargetAngle(level, value), mc.isPaused());
        PoseStack guiGraphics = pose.pose();
        guiGraphics.pushPose();
        try {
            double radiationLevel = player.getPersistentData().getDouble("radiation");
            String radiationText = String.format("%.2f Sv", radiationLevel);
            pose.drawString(mc.font, radiationText, 40, 90, 0xFFFFFF);
            guiGraphics.scale(0.4f, 0.4f, 0.4f);
            pose.blit(DOSIMETER, 0, 10, 0, 0, 256, 256, 256, 256);
            pose.flush();
            renderNeedle(guiGraphics,(float) angle);
        } finally {
            guiGraphics.popPose();
        }
    }

    private static boolean shouldDisplayRadiationInfo(LocalPlayer player) {
        ItemStack stack = player.getMainHandItem();
        boolean isHoldingGeigerCounter = stack.getItem() instanceof ItemCraftingElements<?> && ((ItemCraftingElements<
                ?>) stack.getItem()).getElement().getId() == 40;
        boolean isWearingHazmat = HazmatLike.hasCompleteHazmat(player);
        return isHoldingGeigerCounter || isWearingHazmat;
    }

    private static void updateRadiationSound(EnumLevelRadiation level, long worldTime) {
        int interval = level == EnumLevelRadiation.HIGH || level == EnumLevelRadiation.VERY_HIGH ? 30 : 20;
        if (worldTime % interval != 0)
            return;
        EnumSound sound = switch (level) {
            case LOW -> EnumSound.low_radiation;
            case DEFAULT -> EnumSound.default_radiation;
            case MEDIUM -> EnumSound.medium_radiation;
            case HIGH -> EnumSound.high_radiation;
            case VERY_HIGH -> EnumSound.very_high_radiation;
        };
        playRadiationSound(sound, 1F);
    }

    private static double getTargetAngle(EnumLevelRadiation level, double value) {
        int index = level.ordinal();
        double fraction = Double.isFinite(value) ? Math.max(0, Math.min(1, value / 1000.0)) : 0;
        return DIAL_ANGLES[index] + (DIAL_ANGLES[index + 1] - DIAL_ANGLES[index]) * fraction;
    }

    private static void resetNeedle() {
        needlePlayer = null;
        needleLevel = null;
        lastNeedleNanos = 0;
        needleVelocity = 0;
        needlePhase = 0;
    }

    private static double updateNeedle(LocalPlayer player, Level level, double target, boolean paused) {
        long now = System.nanoTime();
        if (needlePlayer != player || needleLevel != level || lastNeedleNanos == 0
                || now - lastNeedleNanos > 500_000_000L) {
            needlePlayer = player;
            needleLevel = level;
            needleAngle = target;
            needleVelocity = 0;
            needlePhase = 0;
            lastNeedleNanos = now;
            return target;
        }
        double dt = paused ? 0 : Math.max(0, Math.min(0.1,(now - lastNeedleNanos) * 1.0e-9));
        lastNeedleNanos = now;

        double omega = 13.0;
        double damping = 0.78;
        double decay = damping * omega;
        double frequency = omega * Math.sqrt(1.0 - damping * damping);
        double displacement = needleAngle - target;
        double b = (needleVelocity + decay * displacement) / frequency;
        double sin = Math.sin(frequency * dt);
        double cos = Math.cos(frequency * dt);
        double envelope = Math.exp(-decay * dt);
        double nextDisplacement = envelope * (displacement * cos + b * sin);
        needleVelocity = envelope * (-displacement * frequency * sin + b * frequency * cos) - decay * nextDisplacement;
        needleAngle = target + nextDisplacement;
        if (needleAngle < MIN_ANGLE || needleAngle > MAX_ANGLE) {
            needleAngle = Math.max(MIN_ANGLE, Math.min(MAX_ANGLE, needleAngle));
            needleVelocity = 0;
        }
        needlePhase += dt;
        double intensity = (target - MIN_ANGLE) / (MAX_ANGLE - MIN_ANGLE);
        double vibration = (0.35 + intensity * 1.1)
        * (0.68 * Math.sin(needlePhase * 19.0) + 0.32 * Math.sin(needlePhase * 37.0));
        return Math.max(MIN_ANGLE, Math.min(MAX_ANGLE, needleAngle + vibration));
    }

    private static void renderNeedle(PoseStack pose, float angle) {
        pose.pushPose();
        try {
            pose.translate(135.5, 145.5, 1);
            pose.mulPose(Axis.ZP.rotationDegrees(angle));
            Matrix4f matrix = pose.last().pose();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder buffer = Tesselator.getInstance().getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

            pixelRect(buffer, matrix, -1, -65, 1, -60, 0xFF211D23);
            pixelRect(buffer, matrix, -2, -60, 2, -58, 0xFF211D23);
            pixelRect(buffer, matrix, -2, -58, -1, -31, 0xFF211D23);
            pixelRect(buffer, matrix, -1, -58, 0, -31, 0xFFD1C8B5);
            pixelRect(buffer, matrix, 0, -58, 1, -31, 0xFF77717A);
            pixelRect(buffer, matrix, 1, -58, 2, -31, 0xFF211D23);
            pixelRect(buffer, matrix, -3, -31, 3, -29, 0xFF211D23);
            pixelRect(buffer, matrix, -3, -29, -2, -21, 0xFF211D23);
            pixelRect(buffer, matrix, -2, -29, 0, -21, 0xFFD1C8B5);
            pixelRect(buffer, matrix, 0, -29, 2, -21, 0xFF77717A);
            pixelRect(buffer, matrix, 2, -29, 3, -21, 0xFF211D23);
            pixelRect(buffer, matrix, -3, -21, 3, -19, 0xFF211D23);
            BufferUploader.drawWithShader(buffer.end());
        } finally {
            pose.popPose();
        }
    }

    private static void pixelRect(BufferBuilder buffer, Matrix4f matrix,
            float x0, float y0, float x1, float y1, int color) {
        int a = color >>> 24;
        int r = (color >>> 16) & 255;
        int g = (color >>> 8) & 255;
        int b = color & 255;
        buffer.vertex(matrix, x0, y0, 0).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x0, y1, 0).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x1, y1, 0).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x1, y0, 0).color(r, g, b, a).endVertex();
    }
}
