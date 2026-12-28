package com.denfop.client.space;

import com.denfop.Constants;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.event.GameShuttingDownEvent;

import org.lwjgl.system.MemoryStack;

import java.util.OptionalInt;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class TeleportPostProcessor {
    private static final Identifier PLASMA =
            Identifier.fromNamespaceAndPath(
                    Constants.MOD_ID, "textures/effects/teleport/plasma.png");
    private static final RenderPipeline PIPELINE =
            RenderPipeline.builder()
                    .withLocation(
                            Identifier.fromNamespaceAndPath(
                                    Constants.MOD_ID, "pipeline/quantum_teleport"))
                    .withVertexShader("core/screenquad")
                    .withFragmentShader(
                            Identifier.fromNamespaceAndPath(
                                    Constants.MOD_ID, "core/quantum_teleport"))
                    .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                    .withUniform("TeleportInfo", UniformType.UNIFORM_BUFFER)
                    .withSampler("Scene")
                    .withSampler("Plasma")
                    .withCull(false)
                    .build();

    private static GpuTexture scene;
    private static GpuTextureView sceneView;
    private static GpuBuffer uniforms;

    private TeleportPostProcessor() {}

    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(PIPELINE);
    }

    @SubscribeEvent
    public static void render(RenderFrameEvent.Post event) {
        var state = SpaceTeleportClientState.INSTANCE;
        if (!state.hasFx()
                || !TeleportRenderSettings.post
                || !TeleportRenderSettings.quality.post) {
            close();
            return;
        }
        var timeline = state.timeline();
        long now = TeleportAnimationTimeline.now();
        float strength = timeline.intensity(now);
        if (strength <= 0f) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        var target = mc.getMainRenderTarget();
        var color = target.getColorTexture();
        var targetView = target.getColorTextureView();
        if (color == null || targetView == null) {
            return;
        }

        var device = RenderSystem.getDevice();
        if (scene == null
                || scene.getWidth(0) != target.width
                || scene.getHeight(0) != target.height
                || scene.getFormat() != color.getFormat()) {
            close();
            scene =
                    device.createTexture(
                            "IU teleport scene",
                            GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                            color.getFormat(),
                            target.width,
                            target.height,
                            1,
                            1);
            sceneView = device.createTextureView(scene);
            uniforms =
                    device.createBuffer(
                            () -> "IU teleport uniforms",
                            GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                            48);
        }

        var encoder = device.createCommandEncoder();
        encoder.copyTextureToTexture(color, scene, 0, 0, 0, 0, 0, target.width, target.height);
        float[] tint = TeleportCinematicRenderer.palette(state);
        try (MemoryStack memory = MemoryStack.stackPush()) {
            var data = memory.malloc(48);
            data.putFloat(target.width)
                    .putFloat(target.height)
                    .putFloat(strength)
                    .putFloat(timeline.seconds(now));
            data.putFloat(tint[0])
                    .putFloat(tint[1])
                    .putFloat(tint[2])
                    .putFloat(TeleportRenderSettings.motion ? 1f : 0f);
            data.putFloat(TeleportAnimationTimeline.tunnel(state.getFxType()) ? 1f : 0f)
                    .putFloat(TeleportRenderSettings.quality.ordinal())
                    .putFloat(0f)
                    .putFloat(0f)
                    .flip();
            encoder.writeToBuffer(uniforms.slice(), data);
        }

        var plasma = mc.getTextureManager().getTexture(PLASMA);
        var samplers = RenderSystem.getSamplerCache();
        try (var pass =
                encoder.createRenderPass(
                        () -> "IU quantum teleport", targetView, OptionalInt.empty())) {
            pass.setPipeline(PIPELINE);
            pass.setUniform("TeleportInfo", uniforms);
            pass.bindTexture("Scene", sceneView, samplers.getClampToEdge(FilterMode.LINEAR));
            pass.bindTexture(
                    "Plasma",
                    plasma.getTextureView(),
                    samplers.getSampler(
                            AddressMode.REPEAT,
                            AddressMode.REPEAT,
                            FilterMode.LINEAR,
                            FilterMode.LINEAR,
                            false));
            pass.draw(0, 3);
        }
    }

    @SubscribeEvent
    public static void shutdown(GameShuttingDownEvent event) {
        close();
    }

    private static void close() {
        if (sceneView != null) {
            sceneView.close();
            sceneView = null;
        }
        if (scene != null) {
            scene.close();
            scene = null;
        }
        if (uniforms != null) {
            uniforms.close();
            uniforms = null;
        }
    }
}
