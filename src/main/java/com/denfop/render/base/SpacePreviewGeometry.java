package com.denfop.render.base;

import com.denfop.Constants;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class SpacePreviewGeometry {
    private static final RenderPipeline CUBES = pipeline("space_preview_cube", VertexFormat.Mode.QUADS, true);
    private static final RenderPipeline RINGS = pipeline("space_preview_ring", VertexFormat.Mode.TRIANGLE_STRIP, false);
    private static final Map<Identifier, RenderType> CUBE_TYPES = new HashMap<>();
    private static final Map<Identifier, RenderType> RING_TYPES = new HashMap<>();

    private SpacePreviewGeometry() {}

    @SubscribeEvent
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(CUBES);
        event.registerPipeline(RINGS);
    }

    private static RenderPipeline pipeline(String path, VertexFormat.Mode mode, boolean writeDepth) {
        return RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/" + path))
                .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, mode)
                .withCull(false)
                .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, writeDepth))
                .build();
    }

    private static RenderType textured(Map<Identifier, RenderType> types, Identifier texture, RenderPipeline pipeline) {
        return types.computeIfAbsent(texture, id ->
                RenderType.create(pipeline.getLocation().getPath(), RenderSetup.builder(pipeline).withTexture("Sampler0", id).createRenderSetup()));
    }

    public static void drawCube(PoseStack pose, Identifier texture, float size, int tint) {
        if (size <= 0 || texture == null) return;
        var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float n = -size / 2;
        float p = size / 2;
        Matrix4f matrix = pose.last().pose();

        face(buffer, matrix, n,n,n, p,n,n, p,p,n, n,p,n, tint);
        face(buffer, matrix, n,n,p, p,n,p, p,p,p, n,p,p, tint);
        face(buffer, matrix, n,n,p, n,n,n, n,p,n, n,p,p, tint);
        face(buffer, matrix, p,n,p, p,n,n, p,p,n, p,p,p, tint);
        face(buffer, matrix, n,p,n, p,p,n, p,p,p, n,p,p, tint);
        face(buffer, matrix, n,n,n, p,n,n, p,n,p, n,n,p, tint);

        textured(CUBE_TYPES, texture, CUBES).draw(buffer.buildOrThrow());
    }

    private static void face(VertexConsumer output, Matrix4f matrix,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, int tint) {
        output.addVertex(matrix, ax, ay, az).setUv(0, 0).setColor(tint);
        output.addVertex(matrix, bx, by, bz).setUv(1, 0).setColor(tint);
        output.addVertex(matrix, cx, cy, cz).setUv(1, 1).setColor(tint);
        output.addVertex(matrix, dx, dy, dz).setUv(0, 1).setColor(tint);
    }

    public static void drawRing(PoseStack pose, Identifier texture, float radius) {
        var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_TEX_COLOR);
        Matrix4f matrix = pose.last().pose();
        for (int i = 0; i <= 32; i++) {
            float u = i / 32.0F;
            double angle = 2 * Math.PI * u;
            float x = (float) Math.cos(angle);
            float z = (float) Math.sin(angle);
            buffer.addVertex(matrix, x * radius / 0.9F, 0, z * radius / 0.9F).setUv(u, 0).setColor(-1);
            buffer.addVertex(matrix, x * radius, 0, z * radius).setUv(u, 1).setColor(-1);
        }
        textured(RING_TYPES, texture, RINGS).draw(buffer.buildOrThrow());
    }
}
