package com.denfop.api.space.dimension.worldgen.block;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;

import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import java.util.ArrayList;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class SpaceGeyserBlockEntityRenderer
        implements BlockEntityRenderer<
                SpaceGeyserBlockEntity, SpaceGeyserBlockEntityRenderer.State> {

    public SpaceGeyserBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {}

    private void prepareRenderState(
            final SpaceGeyserBlockEntity blockEntity,
            final float partialTick,
            final PoseStack poseStack,
            final State bufferSource,
            final int packedLight,
            final int packedOverlay) {
        final Level level = blockEntity.getLevel();
        if (!(level instanceof ClientLevel)) {
            return;
        }

        final BlockState sourceState = blockEntity.getSourceState();
        if (sourceState == null || sourceState.isAir()) {
            return;
        }

        poseStack.pushPose();

        if (!this.renderExactSourceModel(
                level,
                blockEntity.getBlockPos(),
                sourceState,
                poseStack,
                bufferSource,
                packedLight,
                packedOverlay)) {
            this.renderSpriteFallback(
                    level,
                    blockEntity.getBlockPos(),
                    sourceState,
                    poseStack,
                    bufferSource,
                    packedLight,
                    packedOverlay);
        }

        poseStack.popPose();
    }

    private boolean renderExactSourceModel(
            Level level,
            BlockPos pos,
            BlockState state,
            PoseStack pose,
            State commands,
            int light,
            int overlay) {
        if (!(level instanceof ClientLevel client) || state.getRenderShape() != RenderShape.MODEL)
            return false;
        try {
            Minecraft mc = Minecraft.getInstance();
            BlockStateModel model = mc.getModelManager().getBlockStateModelSet().get(state);
            List<BlockStateModelPart> parts = new ArrayList<>();
            model.collectParts(client, pos, state, RandomSource.create(state.getSeed(pos)), parts);
            if (parts.isEmpty()) return false;
            int maxTint = -1;
            for (BlockStateModelPart part : parts) {
                for (Direction dir : Direction.values()) {
                    for (BakedQuad quad : part.getQuads(dir))
                        maxTint = Math.max(maxTint, quad.materialInfo().tintIndex());
                }
                for (BakedQuad quad : part.getQuads(null))
                    maxTint = Math.max(maxTint, quad.materialInfo().tintIndex());
            }
            var renderState = new BlockModelRenderState();
            renderState.setupModel(new Matrix4f(), true).addAll(parts);
            for (int i = 0; i <= maxTint; i++) {
                var tint = mc.getBlockColors().getTintSource(state, i);
                renderState
                        .tintLayers()
                        .add(tint == null ? -1 : tint.colorInWorld(state, client, pos));
            }
            commands.blockState(renderState, pose, light, overlay);
            return true;
        } catch (RuntimeException invalidModel) {
            return false;
        }
    }

    private void renderSpriteFallback(
            final Level level,
            final BlockPos renderPos,
            final BlockState sourceState,
            final PoseStack poseStack,
            final State bufferSource,
            final int packedLight,
            final int packedOverlay) {
        final Minecraft minecraft = Minecraft.getInstance();
        final BlockStateModel model =
                minecraft.getModelManager().getBlockStateModelSet().get(sourceState);
        final Map<Direction, FaceAppearance> faces =
                this.resolveFaces(level, renderPos, sourceState, model);

        final RenderType renderType = RenderTypes.itemTranslucent(TextureAtlas.LOCATION_BLOCKS);

        bufferSource.geometry(
                poseStack,
                renderType,
                (placement, consumer) -> {
                    PoseStack local = new PoseStack();
                    local.last().set(placement);

                    this.renderFaceUp(
                            local, consumer, faces.get(Direction.UP), packedLight, packedOverlay);
                    this.renderFaceDown(
                            local, consumer, faces.get(Direction.DOWN), packedLight, packedOverlay);
                    this.renderFaceNorth(
                            local,
                            consumer,
                            faces.get(Direction.NORTH),
                            packedLight,
                            packedOverlay);
                    this.renderFaceSouth(
                            local,
                            consumer,
                            faces.get(Direction.SOUTH),
                            packedLight,
                            packedOverlay);
                    this.renderFaceWest(
                            local, consumer, faces.get(Direction.WEST), packedLight, packedOverlay);
                    this.renderFaceEast(
                            local, consumer, faces.get(Direction.EAST), packedLight, packedOverlay);
                });
    }

    private Map<Direction, FaceAppearance> resolveFaces(
            final Level level,
            final BlockPos pos,
            final BlockState state,
            final BlockStateModel model) {
        final Map<Direction, FaceAppearance> map = new EnumMap<>(Direction.class);

        map.put(Direction.UP, this.resolveFace(level, pos, state, model, Direction.UP));
        map.put(Direction.DOWN, this.resolveFace(level, pos, state, model, Direction.DOWN));
        map.put(Direction.NORTH, this.resolveFace(level, pos, state, model, Direction.NORTH));
        map.put(Direction.SOUTH, this.resolveFace(level, pos, state, model, Direction.SOUTH));
        map.put(Direction.WEST, this.resolveFace(level, pos, state, model, Direction.WEST));
        map.put(Direction.EAST, this.resolveFace(level, pos, state, model, Direction.EAST));

        return map;
    }

    private FaceAppearance resolveFace(
            final Level level,
            final BlockPos pos,
            final BlockState state,
            final BlockStateModel model,
            final Direction direction) {
        final Minecraft minecraft = Minecraft.getInstance();
        final BlockColors blockColors = minecraft.getBlockColors();

        final ClientLevel client = (ClientLevel) level;
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(client, pos, state, RandomSource.create(state.getSeed(pos)), parts);
        for (BlockStateModelPart part : parts) {
            List<BakedQuad> direct = part.getQuads(direction);
            if (!direct.isEmpty()) {
                BakedQuad quad = direct.getFirst();
                return new FaceAppearance(
                        quad.materialInfo().sprite(),
                        resolveTint(blockColors, client, pos, state, quad));
            }
        }
        for (BlockStateModelPart part : parts) {
            for (BakedQuad quad : part.getQuads(null)) {
                if (quad.direction() == direction)
                    return new FaceAppearance(
                            quad.materialInfo().sprite(),
                            resolveTint(blockColors, client, pos, state, quad));
            }
        }
        var tint = blockColors.getTintSource(state, 0);
        return new FaceAppearance(
                model.particleMaterial(client, pos, state).sprite(),
                tint == null ? 0xFFFFFF : tint.colorInWorld(state, client, pos));
    }

    private int resolveTint(
            BlockColors colors, ClientLevel level, BlockPos pos, BlockState state, BakedQuad quad) {
        int index = quad.materialInfo().tintIndex();
        if (index < 0) return 0xFFFFFF;
        var source = colors.getTintSource(state, index);
        return source == null ? 0xFFFFFF : source.colorInWorld(state, level, pos);
    }

    private void renderFaceUp(
            final PoseStack poseStack,
            final VertexConsumer consumer,
            final FaceAppearance face,
            final int packedLight,
            final int packedOverlay) {
        final PoseStack.Pose pose = poseStack.last();
        final org.joml.Matrix4fc matrix4f = pose.pose();
        PoseStack.Pose matrix3f = pose;

        final float u0 = face.sprite.getU0();
        final float u1 = face.sprite.getU1();
        final float v0 = face.sprite.getV0();
        final float v1 = face.sprite.getV1();

        final int r = (face.color >> 16) & 255;
        final int g = (face.color >> 8) & 255;
        final int b = face.color & 255;

        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                0.0F,
                1.0F,
                0.0F,
                r,
                g,
                b,
                u0,
                v0,
                packedLight,
                packedOverlay,
                0.0F,
                1.0F,
                0.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                0.0F,
                1.0F,
                1.0F,
                r,
                g,
                b,
                u0,
                v1,
                packedLight,
                packedOverlay,
                0.0F,
                1.0F,
                0.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                1.0F,
                1.0F,
                1.0F,
                r,
                g,
                b,
                u1,
                v1,
                packedLight,
                packedOverlay,
                0.0F,
                1.0F,
                0.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                1.0F,
                1.0F,
                0.0F,
                r,
                g,
                b,
                u1,
                v0,
                packedLight,
                packedOverlay,
                0.0F,
                1.0F,
                0.0F);
    }

    private void renderFaceDown(
            final PoseStack poseStack,
            final VertexConsumer consumer,
            final FaceAppearance face,
            final int packedLight,
            final int packedOverlay) {
        final PoseStack.Pose pose = poseStack.last();
        final org.joml.Matrix4fc matrix4f = pose.pose();
        final PoseStack.Pose matrix3f = pose;

        final float u0 = face.sprite.getU0();
        final float u1 = face.sprite.getU1();
        final float v0 = face.sprite.getV0();
        final float v1 = face.sprite.getV1();

        final int r = (face.color >> 16) & 255;
        final int g = (face.color >> 8) & 255;
        final int b = face.color & 255;

        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                0.0F,
                0.0F,
                0.0F,
                r,
                g,
                b,
                u0,
                v0,
                packedLight,
                packedOverlay,
                0.0F,
                -1.0F,
                0.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                1.0F,
                0.0F,
                0.0F,
                r,
                g,
                b,
                u1,
                v0,
                packedLight,
                packedOverlay,
                0.0F,
                -1.0F,
                0.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                1.0F,
                0.0F,
                1.0F,
                r,
                g,
                b,
                u1,
                v1,
                packedLight,
                packedOverlay,
                0.0F,
                -1.0F,
                0.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                0.0F,
                0.0F,
                1.0F,
                r,
                g,
                b,
                u0,
                v1,
                packedLight,
                packedOverlay,
                0.0F,
                -1.0F,
                0.0F);
    }

    private void renderFaceNorth(
            final PoseStack poseStack,
            final VertexConsumer consumer,
            final FaceAppearance face,
            final int packedLight,
            final int packedOverlay) {
        final PoseStack.Pose pose = poseStack.last();
        final org.joml.Matrix4fc matrix4f = pose.pose();
        final PoseStack.Pose matrix3f = pose;

        final float u0 = face.sprite.getU0();
        final float u1 = face.sprite.getU1();
        final float v0 = face.sprite.getV0();
        final float v1 = face.sprite.getV1();

        final int r = (face.color >> 16) & 255;
        final int g = (face.color >> 8) & 255;
        final int b = face.color & 255;

        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                0.0F,
                0.0F,
                0.0F,
                r,
                g,
                b,
                u0,
                v1,
                packedLight,
                packedOverlay,
                0.0F,
                0.0F,
                -1.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                0.0F,
                1.0F,
                0.0F,
                r,
                g,
                b,
                u0,
                v0,
                packedLight,
                packedOverlay,
                0.0F,
                0.0F,
                -1.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                1.0F,
                1.0F,
                0.0F,
                r,
                g,
                b,
                u1,
                v0,
                packedLight,
                packedOverlay,
                0.0F,
                0.0F,
                -1.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                1.0F,
                0.0F,
                0.0F,
                r,
                g,
                b,
                u1,
                v1,
                packedLight,
                packedOverlay,
                0.0F,
                0.0F,
                -1.0F);
    }

    private void renderFaceSouth(
            final PoseStack poseStack,
            final VertexConsumer consumer,
            final FaceAppearance face,
            final int packedLight,
            final int packedOverlay) {
        final PoseStack.Pose pose = poseStack.last();
        final org.joml.Matrix4fc matrix4f = pose.pose();
        final PoseStack.Pose matrix3f = pose;

        final float u0 = face.sprite.getU0();
        final float u1 = face.sprite.getU1();
        final float v0 = face.sprite.getV0();
        final float v1 = face.sprite.getV1();

        final int r = (face.color >> 16) & 255;
        final int g = (face.color >> 8) & 255;
        final int b = face.color & 255;

        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                0.0F,
                0.0F,
                1.0F,
                r,
                g,
                b,
                u0,
                v1,
                packedLight,
                packedOverlay,
                0.0F,
                0.0F,
                1.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                1.0F,
                0.0F,
                1.0F,
                r,
                g,
                b,
                u1,
                v1,
                packedLight,
                packedOverlay,
                0.0F,
                0.0F,
                1.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                1.0F,
                1.0F,
                1.0F,
                r,
                g,
                b,
                u1,
                v0,
                packedLight,
                packedOverlay,
                0.0F,
                0.0F,
                1.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                0.0F,
                1.0F,
                1.0F,
                r,
                g,
                b,
                u0,
                v0,
                packedLight,
                packedOverlay,
                0.0F,
                0.0F,
                1.0F);
    }

    private void renderFaceWest(
            final PoseStack poseStack,
            final VertexConsumer consumer,
            final FaceAppearance face,
            final int packedLight,
            final int packedOverlay) {
        final PoseStack.Pose pose = poseStack.last();
        final org.joml.Matrix4fc matrix4f = pose.pose();
        final PoseStack.Pose matrix3f = pose;

        final float u0 = face.sprite.getU0();
        final float u1 = face.sprite.getU1();
        final float v0 = face.sprite.getV0();
        final float v1 = face.sprite.getV1();

        final int r = (face.color >> 16) & 255;
        final int g = (face.color >> 8) & 255;
        final int b = face.color & 255;

        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                0.0F,
                0.0F,
                0.0F,
                r,
                g,
                b,
                u0,
                v1,
                packedLight,
                packedOverlay,
                -1.0F,
                0.0F,
                0.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                0.0F,
                0.0F,
                1.0F,
                r,
                g,
                b,
                u1,
                v1,
                packedLight,
                packedOverlay,
                -1.0F,
                0.0F,
                0.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                0.0F,
                1.0F,
                1.0F,
                r,
                g,
                b,
                u1,
                v0,
                packedLight,
                packedOverlay,
                -1.0F,
                0.0F,
                0.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                0.0F,
                1.0F,
                0.0F,
                r,
                g,
                b,
                u0,
                v0,
                packedLight,
                packedOverlay,
                -1.0F,
                0.0F,
                0.0F);
    }

    private void renderFaceEast(
            final PoseStack poseStack,
            final VertexConsumer consumer,
            final FaceAppearance face,
            final int packedLight,
            final int packedOverlay) {
        final PoseStack.Pose pose = poseStack.last();
        final org.joml.Matrix4fc matrix4f = pose.pose();
        final PoseStack.Pose matrix3f = pose;

        final float u0 = face.sprite.getU0();
        final float u1 = face.sprite.getU1();
        final float v0 = face.sprite.getV0();
        final float v1 = face.sprite.getV1();

        final int r = (face.color >> 16) & 255;
        final int g = (face.color >> 8) & 255;
        final int b = face.color & 255;

        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                1.0F,
                0.0F,
                0.0F,
                r,
                g,
                b,
                u0,
                v1,
                packedLight,
                packedOverlay,
                1.0F,
                0.0F,
                0.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                1.0F,
                1.0F,
                0.0F,
                r,
                g,
                b,
                u0,
                v0,
                packedLight,
                packedOverlay,
                1.0F,
                0.0F,
                0.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                1.0F,
                1.0F,
                1.0F,
                r,
                g,
                b,
                u1,
                v0,
                packedLight,
                packedOverlay,
                1.0F,
                0.0F,
                0.0F);
        this.vertex(
                consumer,
                matrix4f,
                matrix3f,
                1.0F,
                0.0F,
                1.0F,
                r,
                g,
                b,
                u1,
                v1,
                packedLight,
                packedOverlay,
                1.0F,
                0.0F,
                0.0F);
    }

    private void vertex(
            final VertexConsumer consumer,
            final org.joml.Matrix4fc pose,
            final PoseStack.Pose normal,
            final float x,
            final float y,
            final float z,
            final int r,
            final int g,
            final int b,
            final float u,
            final float v,
            final int packedLight,
            final int packedOverlay,
            final float nx,
            final float ny,
            final float nz) {
        consumer.addVertex(pose, x, y, z)
                .setColor(r, g, b, 255)
                .setUv(u, v)
                .setOverlay(packedOverlay == 0 ? OverlayTexture.NO_OVERLAY : packedOverlay)
                .setLight(packedLight)
                .setNormal(normal, nx, ny, nz);
    }

    private record FaceAppearance(TextureAtlasSprite sprite, int color) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            SpaceGeyserBlockEntity tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        state.blocks.clear();
        state.geometry.clear();
        prepareRenderState(
                tile,
                partialTicks,
                new PoseStack(),
                state,
                state.lightCoords,
                OverlayTexture.NO_OVERLAY);
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (var block : state.blocks) {
            pose.pushPose();
            try {
                pose.mulPose(block.transform());
                block.model().submitMultiLayer(pose, collector, block.light(), block.overlay(), 0);
            } finally {
                pose.popPose();
            }
        }
        for (var part : state.geometry) {
            pose.pushPose();
            try {
                pose.mulPose(part.transform());
                collector.submitCustomGeometry(pose, part.type(), part.renderer());
            } finally {
                pose.popPose();
            }
        }
    }

    public static final class State extends BlockEntityRenderState {
        private final List<BlockPlacement> blocks = new ArrayList<>();
        private final List<GeometryPlacement> geometry = new ArrayList<>();

        private void block(BlockState block, PoseStack pose, int light, int overlay) {
            var model = new BlockModelRenderState();
            Minecraft.getInstance()
                    .getBlockModelResolver()
                    .update(model, block, BlockDisplayContext.create());
            blockState(model, pose, light, overlay);
        }

        private void blockState(
                BlockModelRenderState model, PoseStack pose, int light, int overlay) {
            if (!model.isEmpty())
                blocks.add(
                        new BlockPlacement(
                                model, new Matrix4f(pose.last().pose()), light, overlay));
        }

        private void geometry(
                PoseStack pose,
                RenderType type,
                SubmitNodeCollector.CustomGeometryRenderer renderer) {
            geometry.add(new GeometryPlacement(new Matrix4f(pose.last().pose()), type, renderer));
        }
    }

    private record BlockPlacement(
            BlockModelRenderState model, Matrix4f transform, int light, int overlay) {}

    private record GeometryPlacement(
            Matrix4f transform,
            RenderType type,
            SubmitNodeCollector.CustomGeometryRenderer renderer) {}
}
