package com.denfop.render.base;

import com.denfop.Constants;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.joml.Matrix4fc;

import java.util.Optional;

public final class WorldOverlayRenderTypes {
    private static final RenderPipeline QUAD_PIPELINE =
            pipeline("overlay_quads", VertexFormat.Mode.QUADS, Optional.empty());
    private static final RenderPipeline TRIANGLE_PIPELINE =
            pipeline("overlay_triangles", VertexFormat.Mode.TRIANGLES, Optional.empty());
    private static final RenderPipeline TRANSLUCENT_DEPTH_PIPELINE =
            pipeline(
                    "overlay_translucent_depth",
                    VertexFormat.Mode.QUADS,
                    Optional.of(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false)));
    private static final RenderPipeline TRANSLUCENT_DEPTH_TRIANGLES_PIPELINE =
            pipeline("overlay_translucent_depth_triangles", VertexFormat.Mode.TRIANGLES,
                    Optional.of(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false)));
    private static final RenderPipeline WEATHER_PIPELINE =
            pipeline(
                    "pollution_weather",
                    VertexFormat.Mode.QUADS,
                    Optional.of(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false)));

    public static final RenderType QUADS =
            type("iu_overlay_quads", QUAD_PIPELINE, OutputTarget.MAIN_TARGET);
    public static final RenderType TRIANGLES =
            type("iu_overlay_triangles", TRIANGLE_PIPELINE, OutputTarget.MAIN_TARGET);
    public static final RenderType TRANSLUCENT_DEPTH =
            RenderType.create(
                    "iu_overlay_translucent_depth",
                    RenderSetup.builder(TRANSLUCENT_DEPTH_PIPELINE)
                            .sortOnUpload()
                            .createRenderSetup());
    public static final RenderType TRANSLUCENT_DEPTH_TRIANGLES =
            type("iu_overlay_translucent_depth_triangles", TRANSLUCENT_DEPTH_TRIANGLES_PIPELINE, OutputTarget.MAIN_TARGET);
    public static final RenderType WEATHER =
            type("iu_pollution_weather", WEATHER_PIPELINE, OutputTarget.WEATHER_TARGET);

    private WorldOverlayRenderTypes() {}

    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(QUAD_PIPELINE);
        event.registerPipeline(TRIANGLE_PIPELINE);
        event.registerPipeline(TRANSLUCENT_DEPTH_PIPELINE);
        event.registerPipeline(TRANSLUCENT_DEPTH_TRIANGLES_PIPELINE);
        event.registerPipeline(WEATHER_PIPELINE);
    }

    public static void withView(Matrix4fc view, Runnable draw) {
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.set(view);
        try {
            draw.run();
        } finally {
            modelView.popMatrix();
        }
    }

    private static RenderPipeline pipeline(
            String name, VertexFormat.Mode mode, Optional<DepthStencilState> depth) {
        return RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/" + name))
                .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, mode)
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(depth)
                .withCull(false)
                .build();
    }

    private static RenderType type(String name, RenderPipeline pipeline, OutputTarget target) {
        return RenderType.create(
                name, RenderSetup.builder(pipeline).setOutputTarget(target).createRenderSetup());
    }
}
