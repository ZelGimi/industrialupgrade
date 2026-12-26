package com.denfop.api.multiblock.preview;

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
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class BrightMultiblockGeometry {
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final RenderPipeline OPAQUE_PIPELINE =
            pipeline("multiblock_bright_opaque", false);
    private static final RenderPipeline TRANSLUCENT_PIPELINE =
            pipeline("multiblock_bright_translucent", true);
    private static final RenderType OPAQUE =
            type("iu_multiblock_bright_opaque", OPAQUE_PIPELINE, false);
    private static final RenderType TRANSLUCENT =
            type("iu_multiblock_bright_translucent", TRANSLUCENT_PIPELINE, true);

    private final SubmitNodeStorage nodes = new SubmitNodeStorage();
    private final List<Face> opaque = new ArrayList<>();
    private final List<Face> translucent = new ArrayList<>();

    @SubscribeEvent
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(OPAQUE_PIPELINE);
        event.registerPipeline(TRANSLUCENT_PIPELINE);
    }

    private static RenderPipeline pipeline(String path, boolean transparent) {
        return RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/" + path))
                .withFragmentShader(
                        Identifier.fromNamespaceAndPath(Constants.MOD_ID, "core/multiblock_bright"))
                .withShaderDefine("IU_ALPHA_CUTOFF", transparent ? 0.003F : 0.1F)
                .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                .withColorTargetState(
                        transparent
                                ? new ColorTargetState(BlendFunction.TRANSLUCENT)
                                : ColorTargetState.DEFAULT)
                .withDepthStencilState(
                        new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, !transparent))
                .withCull(false)
                .build();
    }

    private static RenderType type(String name, RenderPipeline pipeline, boolean transparent) {
        var setup =
                RenderSetup.builder(pipeline)
                        .withTexture(
                                "Sampler0",
                                TextureAtlas.LOCATION_BLOCKS,
                                () ->
                                        RenderSystem.getSamplerCache()
                                                .getSampler(
                                                        AddressMode.CLAMP_TO_EDGE,
                                                        AddressMode.CLAMP_TO_EDGE,
                                                        FilterMode.NEAREST,
                                                        FilterMode.NEAREST,
                                                        false));
        if (transparent) setup.sortOnUpload();
        return RenderType.create(name, setup.createRenderSetup());
    }

    public boolean collect(BlockModelRenderState model, PoseStack pose) {
        nodes.clear();
        boolean found = false;
        try {

            model.submit(pose, nodes, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            for (var collection : nodes.getSubmitsPerOrder().values()) {
                for (var submit : collection.getBlockModelSubmits()) {
                    for (var part : submit.modelParts()) {
                        for (Direction direction : DIRECTIONS) {
                            for (BakedQuad quad : part.getQuads(direction)) {
                                add(quad, submit.pose(), submit.tintLayers());
                                found = true;
                            }
                        }
                        for (BakedQuad quad : part.getQuads(null)) {
                            add(quad, submit.pose(), submit.tintLayers());
                            found = true;
                        }
                    }
                }
            }
            return found;
        } finally {
            nodes.clear();
        }
    }

    private void add(BakedQuad quad, PoseStack.Pose pose, int[] tints) {
        int index = quad.materialInfo().tintIndex();
        int tint = index >= 0 && index < tints.length ? tints[index] : -1;

        int shade =
                !quad.materialInfo().shade()
                        ? 255
                        : switch (quad.direction()) {
                            case UP -> 255;
                            case NORTH, SOUTH -> 242;
                            case EAST, WEST -> 232;
                            case DOWN -> 218;
                        };
        int shadeColor = 0xFF000000 | shade << 16 | shade << 8 | shade;
        Face face = new Face(quad, pose, ARGB.multiply(tint | 0xFF000000, shadeColor));
        switch (quad.materialInfo().layer()) {
            case SOLID, CUTOUT -> opaque.add(face);
            case TRANSLUCENT -> translucent.add(face);
        }
    }

    public void drawOpaque(MultiBufferSource.BufferSource buffers) {
        draw(buffers, OPAQUE, opaque);
    }

    public void drawTranslucent(MultiBufferSource.BufferSource buffers) {
        draw(buffers, TRANSLUCENT, translucent);
    }

    private static void draw(
            MultiBufferSource.BufferSource buffers, RenderType type, List<Face> faces) {
        if (faces.isEmpty()) return;
        try {
            VertexConsumer consumer = buffers.getBuffer(type);
            for (Face face : faces) {
                for (int i = 0; i < BakedQuad.VERTEX_COUNT; i++) {
                    var p = face.quad().position(i);
                    long uv = face.quad().packedUV(i);
                    int color = ARGB.multiply(face.color(), face.quad().bakedColors().color(i));
                    consumer.addVertex(face.pose().pose(), p.x(), p.y(), p.z())
                            .setUv(UVPair.unpackU(uv), UVPair.unpackV(uv))
                            .setColor(color);
                }
            }
            buffers.endBatch(type);
        } finally {
            faces.clear();
        }
    }

    private record Face(BakedQuad quad, PoseStack.Pose pose, int color) {}
}
