package com.denfop.screen;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

final class ScannerBlockModels {
    private static final Direction[] DIRECTIONS = Direction.values();
    static final int ALL_FACES = (1 << DIRECTIONS.length) - 1;
    private final List<BlockStateModelPart> parts = new ArrayList<>();
    private final QuadInstance instance = new QuadInstance();

    void emit(Minecraft minecraft, BlockAndTintGetter world, BlockState state, BlockPos pos,
              RandomSource random, long seed, PoseStack.Pose pose, int mask, int color, int light,
              Function<RenderType, @Nullable VertexConsumer> consumerForLayer) {
        if (state.getRenderShape() != RenderShape.MODEL || mask == 0) {
            return;
        }
        var model = minecraft.getModelManager().getBlockStateModelSet().get(state);
        this.parts.clear();
        random.setSeed(seed);
        model.collectParts(world, pos, state, random, this.parts);
        this.instance.setLightCoords(light);
        for (BlockStateModelPart part : this.parts) {
            for (int face = 0; face <= DIRECTIONS.length; face++) {
                Direction direction = face == DIRECTIONS.length ? null : DIRECTIONS[face];
                for (BakedQuad quad : part.getQuads(direction)) {
                    if ((mask & (1 << quad.direction().ordinal())) == 0) {
                        continue;
                    }
                    VertexConsumer consumer = consumerForLayer.apply(layer(quad.materialInfo().layer()));
                    if (consumer != null) {
                        int tintIndex = quad.materialInfo().tintIndex();
                        var colorSource = tintIndex < 0 ? null : minecraft.getBlockColors().getTintSource(state, tintIndex);
                        int quadColor = colorSource == null ? -1 : colorSource.colorInWorld(state, world, pos) | 0xFF000000;
                        this.instance.setColor(ARGB.multiply(color, quadColor));
                        consumer.putBakedQuad(pose, quad, this.instance);
                    }
                }
            }
        }
    }

    void emitDamage(Minecraft minecraft, BlockAndTintGetter world, BlockState state, BlockPos pos,
                    RandomSource random, PoseStack.Pose pose, int mask, int light,
                    MultiBufferSource.BufferSource buffers, int stage) {
        if (stage >= 0 && stage < ModelBakery.DESTROY_TYPES.size()) {
            VertexConsumer damage = new SheetedDecalTextureGenerator(
                    buffers.getBuffer(ModelBakery.DESTROY_TYPES.get(stage)), pose, 1.0F);
            emit(minecraft, world, state, pos, random, state.getSeed(pos), pose, mask, -1, light, layer -> damage);
        }
    }

    static RenderType layer(ChunkSectionLayer layer) {
        return switch (layer) {
            case SOLID -> RenderTypes.solidMovingBlock();
            case CUTOUT -> RenderTypes.cutoutMovingBlock();
            case TRANSLUCENT -> RenderTypes.translucentMovingBlock();
        };
    }
}
