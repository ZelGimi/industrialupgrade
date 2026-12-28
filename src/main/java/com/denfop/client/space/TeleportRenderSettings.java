package com.denfop.client.space;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public final class TeleportRenderSettings {
    public enum Quality {
        LOW(16, 64, 1, false),
        MEDIUM(32, 256, 2, true),
        HIGH(64, 768, 4, true),
        ULTRA(96, 2048, 6, true);
        public final int segments, particles, spirals;
        public final boolean post;

        Quality(int s, int p, int h, boolean b) {
            segments = s;
            particles = p;
            spirals = h;
            post = b;
        }
    }

    public static Quality quality = Quality.MEDIUM;
    public static boolean post = true,
            motion = true,
            flashes = false,
            sound = true,
            modelEffects = true;
    private static boolean loaded;

    public static void load() {
        if (loaded) return;
        loaded = true;
        Path path = Path.of("config", "industrialupgrade-teleport-client.properties");
        Properties p = new Properties();
        try {
            if (Files.isRegularFile(path))
                try (InputStream in = Files.newInputStream(path)) {
                    p.load(in);
                }
            try {
                quality =
                        Quality.valueOf(
                                p.getProperty("quality", "MEDIUM")
                                        .trim()
                                        .toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
            }
            post = flag(p, "post", true);
            motion = flag(p, "motion", true);
            flashes = flag(p, "flashes", false);
            sound = flag(p, "sound", true);
            modelEffects = flag(p, "modelEffects", true);
            if (!Files.exists(path)) {
                Files.createDirectories(path.getParent());
                p.setProperty("quality", quality.name());
                p.setProperty("post", "true");
                p.setProperty("motion", "true");
                p.setProperty("flashes", "false");
                p.setProperty("sound", "true");
                p.setProperty("modelEffects", "true");
                try (OutputStream out = Files.newOutputStream(path)) {
                    p.store(
                            out,
                            "Industrial Upgrade Quantum Teleportation V2 - restart client after"
                                + " editing");
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            com.mojang.logging.LogUtils.getLogger()
                    .warn("[IU/Teleport] Cannot load client settings", e);
        }
    }

    private static boolean flag(Properties p, String key, boolean def) {
        return Boolean.parseBoolean(p.getProperty(key, Boolean.toString(def)));
    }
}
