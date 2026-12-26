package com.denfop.render.base;

import com.denfop.Constants;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

import java.util.Optional;

public final class RenderType {

    public static final net.minecraft.client.renderer.rendertype.RenderType LEASH = leash("leash_circle", false, false);
    public static final net.minecraft.client.renderer.rendertype.RenderType LEASH1 = leash("leash_circle_depth", true, false);
    public static final net.minecraft.client.renderer.rendertype.RenderType LEASH_TRANSPARENT = leash("leash_circle_transparent", false, true);

    public static final net.minecraft.client.renderer.rendertype.RenderType PIPE_XRAY =
            net.minecraft.client.renderer.rendertype.RenderType.create("pipe_xray",
                    RenderSetup.builder(RenderPipelines.SOLID_BLOCK.toBuilder()
                                    .withLocation(pipelineId("pipe_xray"))
                                    .withDepthStencilState(Optional.empty())
                                    .withCull(false)
                                    .build())
                            .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS, () -> RenderSystem.getSamplerCache()
                                    .getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
                                            FilterMode.NEAREST, FilterMode.NEAREST, false))
                            .useLightmap()
                            .createRenderSetup());

    public static final net.minecraft.client.renderer.rendertype.RenderType QUAD_TRANSPARENT_OVER_WATER =
            net.minecraft.client.renderer.rendertype.RenderType.create("quad_transparent_over_water",
                    RenderSetup.builder(RenderPipelines.DEBUG_QUADS.toBuilder()
                                    .withLocation(pipelineId("quad_transparent_over_water"))
                                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                                    .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
                                    .build())
                            .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                            .sortOnUpload()
                            .createRenderSetup());

    private RenderType() {}

    private static net.minecraft.client.renderer.rendertype.RenderType leash(String name, boolean depth, boolean translucent) {
        RenderPipeline.Builder pipeline = RenderPipelines.DEBUG_QUADS.toBuilder()
                .withLocation(pipelineId(name))
                .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLE_STRIP)
                .withDepthStencilState(depth ? Optional.of(DepthStencilState.DEFAULT) : Optional.empty());
        if (translucent) {
            pipeline.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
        }
        return net.minecraft.client.renderer.rendertype.RenderType.create(name, RenderSetup.builder(pipeline.build()).createRenderSetup());
    }

    private static Identifier pipelineId(String name) {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/" + name);
    }
}
