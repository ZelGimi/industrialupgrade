package com.denfop.screen;

import com.denfop.Constants;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

import java.util.Optional;

final class ScannerRenderTypes {

    static final RenderType CHUNK_OUTLINE = RenderType.create("vein_sensor_chunk_outline",
            RenderSetup.builder(RenderPipelines.DEBUG_QUADS.toBuilder()
                    .withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/vein_sensor_chunk_outline"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.DEBUG_LINES)
                    .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
                    .build()).createRenderSetup());

    private ScannerRenderTypes() {}

    static RenderType oreXray(boolean gpu, boolean cull) {
        String name = gpu ? "vein_sensor_ore_xray_gpu" : "vein_sensor_ore_xray";
        return xray(name, gpu, cull);
    }

    static RenderType geologyXray() {
        return xray("vein_geology_xray", false, false);
    }

    private static RenderType xray(String name, boolean gpu, boolean cull) {
        RenderPipeline pipeline = RenderPipelines.TRANSLUCENT_BLOCK.toBuilder()
                .withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/" + name))
                .withDepthStencilState(Optional.empty())
                .withCull(cull)
                .build();
        RenderSetup.RenderSetupBuilder setup = RenderSetup.builder(pipeline).useLightmap()
                .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS, () -> RenderSystem.getSamplerCache()
                        .getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
                                FilterMode.LINEAR, FilterMode.NEAREST, true));
        if (!gpu) {
            setup.sortOnUpload();
        }
        return RenderType.create(name, setup.createRenderSetup());
    }
}
