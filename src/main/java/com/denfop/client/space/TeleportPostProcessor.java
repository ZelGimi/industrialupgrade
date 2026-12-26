package com.denfop.client.space;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import org.lwjgl.opengl.GL33;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class TeleportPostProcessor {
    private static int program, vao, copy, plasmaTexture, width,
            height;
    private static boolean failed;

    private TeleportPostProcessor() {}

    public static boolean compatible() {
        ModList list = ModList.get();
        return !list.isLoaded("iris") && !list.isLoaded("oculus") && !list.isLoaded("optifine") && !list.isLoaded("sodium")
                && !list.isLoaded("embeddium") && !list.isLoaded("rubidium");
    }

    public static void close() {
        if (copy != 0)
            GL33.glDeleteTextures(copy);
        if (plasmaTexture != 0)
            GL33.glDeleteTextures(plasmaTexture);
        if (vao != 0)
            GL33.glDeleteVertexArrays(vao);
        if (program != 0)
            GL33.glDeleteProgram(program);
        program = vao = copy = plasmaTexture = width = height = 0;
        failed = false;
    }

    public static void apply(SpaceTeleportClientState s, float[] color) {
        if (failed || !TeleportRenderSettings.post || !TeleportRenderSettings.quality.post || !compatible())
            return;

        if (GL33.glGetInteger(GL33.GL_READ_FRAMEBUFFER_BINDING) != GL33.glGetInteger(GL33.GL_DRAW_FRAMEBUFFER_BINDING)
                || GL33.glGetInteger(GL33.GL_SAMPLES) > 0 || GL33.glGetInteger(GL33.GL_READ_BUFFER) == GL33.GL_NONE
                || GL33.glGetInteger(GL33.GL_PIXEL_UNPACK_BUFFER_BINDING) != 0)
            return;
        int[] viewport = new int[4];
        GL33.glGetIntegerv(GL33.GL_VIEWPORT, viewport);
        int w = viewport[2], h = viewport[3];
        if (w < 2 || h < 2 || w > 8192 || h > 8192)
            return;
        int oldProgram = GL33.glGetInteger(GL33.GL_CURRENT_PROGRAM),
                oldVao = GL33.glGetInteger(GL33.GL_VERTEX_ARRAY_BINDING),
                oldActive = GL33.glGetInteger(GL33.GL_ACTIVE_TEXTURE);
        GL33.glActiveTexture(GL33.GL_TEXTURE1);
        int oldPlasma = GL33.glGetInteger(GL33.GL_TEXTURE_BINDING_2D);
        GL33.glActiveTexture(GL33.GL_TEXTURE0);
        int oldTexture = GL33.glGetInteger(GL33.GL_TEXTURE_BINDING_2D);
        boolean depth = GL33.glIsEnabled(GL33.GL_DEPTH_TEST),
                blend = GL33.glIsEnabled(GL33.GL_BLEND), cull = GL33.glIsEnabled(GL33.GL_CULL_FACE),
                scissor = GL33.glIsEnabled(GL33.GL_SCISSOR_TEST);
        try {
            if (program == 0)
                init();
            GL33.glActiveTexture(GL33.GL_TEXTURE1);
            if (plasmaTexture == 0)
                loadPlasma();
            GL33.glBindTexture(GL33.GL_TEXTURE_2D, plasmaTexture);
            GL33.glActiveTexture(GL33.GL_TEXTURE0);
            if (copy == 0)
                copy = GL33.glGenTextures();
            GL33.glBindTexture(GL33.GL_TEXTURE_2D, copy);
            if (w != width || h != height) {
                GL33.glTexParameteri(GL33.GL_TEXTURE_2D, GL33.GL_TEXTURE_MIN_FILTER, GL33.GL_LINEAR);
                GL33.glTexParameteri(GL33.GL_TEXTURE_2D, GL33.GL_TEXTURE_MAG_FILTER, GL33.GL_LINEAR);
                GL33.glTexParameteri(GL33.GL_TEXTURE_2D, GL33.GL_TEXTURE_WRAP_S, GL33.GL_CLAMP_TO_EDGE);
                GL33.glTexParameteri(GL33.GL_TEXTURE_2D, GL33.GL_TEXTURE_WRAP_T, GL33.GL_CLAMP_TO_EDGE);
                GL33.glTexImage2D(GL33.GL_TEXTURE_2D, 0, GL33.GL_RGBA8, w, h, 0, GL33.GL_RGBA, GL33.GL_UNSIGNED_BYTE,
                        0L);
                width = w;
                height = h;
            }
            GL33.glCopyTexSubImage2D(GL33.GL_TEXTURE_2D, 0, 0, 0, viewport[0], viewport[1], w, h);
            GL33.glDisable(GL33.GL_DEPTH_TEST);
            GL33.glDisable(GL33.GL_BLEND);
            GL33.glDisable(GL33.GL_CULL_FACE);
            GL33.glDisable(GL33.GL_SCISSOR_TEST);
            GL33.glUseProgram(program);
            GL33.glBindVertexArray(vao);
            GL33.glUniform1i(GL33.glGetUniformLocation(program, "Scene"), 0);
            GL33.glUniform1i(GL33.glGetUniformLocation(program, "Plasma"), 1);
            GL33.glUniform2f(GL33.glGetUniformLocation(program, "Resolution"), w, h);
            GL33.glUniform3f(GL33.glGetUniformLocation(program, "Tint"), color[0], color[1], color[2]);
            GL33.glUniform1f(GL33.glGetUniformLocation(program, "Strength"), s.timeline().intensity(TeleportAnimationTimeline
                    .now()));
            GL33.glUniform1f(GL33.glGetUniformLocation(program, "Time"), s.timeline().seconds(TeleportAnimationTimeline
                    .now()));
            GL33.glUniform1f(GL33.glGetUniformLocation(program, "Transit"), TeleportAnimationTimeline.tunnel(s.getFxType())
                    ? 1 : 0);
            GL33.glUniform1f(GL33.glGetUniformLocation(program, "Motion"), TeleportRenderSettings.motion ? 1
                    : 0);
            GL33.glUniform1i(GL33.glGetUniformLocation(program, "Quality"), TeleportRenderSettings.quality.ordinal());
            GL33.glDrawArrays(GL33.GL_TRIANGLES, 0, 3);
        } catch (Exception e) {
            close();
            failed = true;
            com.mojang.logging.LogUtils.getLogger().warn("[IU/Teleport] Post-processing disabled for this effect",
                    e);
        }
        finally {
            GL33.glUseProgram(oldProgram);
            GL33.glBindVertexArray(oldVao);
            GL33.glActiveTexture(GL33.GL_TEXTURE0);
            GL33.glBindTexture(GL33.GL_TEXTURE_2D, oldTexture);
            GL33.glActiveTexture(GL33.GL_TEXTURE1);
            GL33.glBindTexture(GL33.GL_TEXTURE_2D, oldPlasma);
            GL33.glActiveTexture(oldActive);
            set(GL33.GL_DEPTH_TEST, depth);
            set(GL33.GL_BLEND, blend);
            set(GL33.GL_CULL_FACE, cull);
            set(GL33.GL_SCISSOR_TEST, scissor);
        }
    }

    private static void set(int cap, boolean on) {
        if (on)
            GL33.glEnable(cap);
        else
            GL33.glDisable(cap);
    }

    private static String read(String name) throws Exception {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("industrialupgrade", "shaders/teleport/"
                + name);
        try (InputStream in = Minecraft.getInstance().getResourceManager().getResource(id).orElseThrow().open()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void loadPlasma() throws Exception {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("industrialupgrade", "textures/effects/teleport/plasma.png");
        java.awt.image.BufferedImage image;
        try (InputStream in = Minecraft.getInstance().getResourceManager().getResource(id).orElseThrow().open()) {
            image = javax.imageio.ImageIO.read(in);
        }
        if (image == null || image.getWidth() != 128 || image.getHeight() != 128)
            throw new IllegalArgumentException("Teleport plasma texture must be 128x128");
        java.nio.ByteBuffer data = java.nio.ByteBuffer.allocateDirect(128 * 128);
        for (int y = 0; y < 128; y++)
            for (int x = 0; x < 128; x++)
                data.put((byte) image.getRaster().getSample(x, y, 0));
        data.flip();
        plasmaTexture = GL33.glGenTextures();
        GL33.glBindTexture(GL33.GL_TEXTURE_2D, plasmaTexture);
        GL33.glTexParameteri(GL33.GL_TEXTURE_2D, GL33.GL_TEXTURE_MIN_FILTER, GL33.GL_LINEAR);
        GL33.glTexParameteri(GL33.GL_TEXTURE_2D, GL33.GL_TEXTURE_MAG_FILTER, GL33.GL_LINEAR);
        GL33.glTexParameteri(GL33.GL_TEXTURE_2D, GL33.GL_TEXTURE_WRAP_S, GL33.GL_REPEAT);
        GL33.glTexParameteri(GL33.GL_TEXTURE_2D, GL33.GL_TEXTURE_WRAP_T, GL33.GL_REPEAT);
        GL33.glTexImage2D(GL33.GL_TEXTURE_2D, 0, GL33.GL_R8, 128, 128, 0, GL33.GL_RED, GL33.GL_UNSIGNED_BYTE,
                data);
    }

    private static int shader(int kind, String source) {
        int shader = GL33.glCreateShader(kind);
        GL33.glShaderSource(shader, source);
        GL33.glCompileShader(shader);
        if (GL33.glGetShaderi(shader, GL33.GL_COMPILE_STATUS) == 0) {
            String error = GL33.glGetShaderInfoLog(shader);
            GL33.glDeleteShader(shader);
            throw new IllegalStateException(error);
        }
        return shader;
    }

    private static void init() throws Exception {
        int vs = 0, fs = 0;
        try {
            vs = shader(GL33.GL_VERTEX_SHADER, read("quantum.vsh"));
            fs = shader(GL33.GL_FRAGMENT_SHADER, read("quantum.fsh"));
            program = GL33.glCreateProgram();
            GL33.glAttachShader(program, vs);
            GL33.glAttachShader(program, fs);
            GL33.glLinkProgram(program);
            if (GL33.glGetProgrami(program, GL33.GL_LINK_STATUS) == 0)
                throw new IllegalStateException(GL33.glGetProgramInfoLog(program));
            vao = GL33.glGenVertexArrays();
        } finally {
            if (vs != 0)
                GL33.glDeleteShader(vs);
            if (fs != 0)
                GL33.glDeleteShader(fs);
        }
    }
}
