package com.denfop.render.heat;

import com.denfop.blockentity.base.BlockEntityBase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import com.denfop.Constants;
import com.denfop.mixin.access.LevelRendererAccessor;
import com.denfop.render.base.WorldOverlayRenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT)
public final class MachineHeatOverlay {
    private static final float MAX_ALPHA = 0.78F;
    private static final double RANGE_SQUARED = 64.0 * 64.0;
    private static final double SURFACE_OFFSET = 0.0015D;
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final Map<BlockEntityBase, Entry> HOT = new IdentityHashMap<>();
    private static final RenderType HEAT_LAYER = MachineHeatRenderType.LAYER;
    private static ClientLevel currentLevel;

    private MachineHeatOverlay() {}

    public static void tick(BlockEntityBase tile, float target) {
        if (!(tile.getLevel() instanceof ClientLevel level)) return;
        if (currentLevel != level) {
            HOT.clear();
            currentLevel = level;
        }
        Entry entry = HOT.get(tile);
        if (entry == null && target <= 0.0F) return;
        if (entry == null) {
            entry = new Entry();
            HOT.put(tile, entry);
        }

        entry.previous = entry.heat;
        if (Float.compare(target, entry.target) != 0) {
            entry.start = entry.heat;
            entry.target = target;
            entry.elapsed = 0;
        }
        entry.elapsed = Math.min(5, entry.elapsed + 1);
        entry.heat =
                entry.elapsed == 5
                        ? entry.target
                        : Mth.lerp(entry.elapsed / 5.0F, entry.start, entry.target);
        if (target == 0.0F && entry.heat == 0.0F && entry.previous == 0.0F) HOT.remove(tile);
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() == currentLevel) clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        HOT.clear();
        currentLevel = null;
    }

    private static final ContextKey<List<HeatBlock>> FRAME =
            new ContextKey<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "machine_heat"));

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        ClientLevel level = event.getLevel();
        if (level != currentLevel || HOT.isEmpty()) {
            event.getRenderState().setRenderData(FRAME, null);
            return;
        }
        float partial =
                Mth.clamp(event.getDeltaTracker().getGameTimeDeltaPartialTick(false), 0.0F, 1.0F);
        Vec3 camera = event.getRenderState().cameraRenderState.pos;
        List<HeatBlock> blocks = new ArrayList<>();
        Iterator<Map.Entry<BlockEntityBase, Entry>> iterator = HOT.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BlockEntityBase, Entry> item = iterator.next();
            BlockEntityBase tile = item.getKey();
            BlockPos pos = tile.getBlockPos();
            if (tile.isRemoved()
                    || tile.getLevel() != level
                    || !level.hasChunkAt(pos)
                    || level.getBlockEntity(pos) != tile) {
                iterator.remove();
                continue;
            }
            Entry entry = item.getValue();
            float heat = Mth.clamp(Mth.lerp(partial, entry.previous, entry.heat), 0.0F, 1.0F);
            if (heat <= 0
                    || camera.distanceToSqr(Vec3.atCenterOf(pos)) > RANGE_SQUARED
                    || !event.getFrustum().isVisible(new AABB(pos).inflate(0.01D))) continue;
            BlockState state = tile.getBlockState();
            if (state.getRenderShape() != RenderShape.MODEL) continue;
            BlockStateModel model =
                    Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
            entry.ensureModel(level, pos, state, model, level.getModelData(pos));
            int visibleFaces = 0;
            int[] lights = new int[DIRECTIONS.length];
            for (Direction direction : DIRECTIONS) {
                int index = direction.ordinal();
                BlockPos neighbor = pos.relative(direction);
                if (Block.shouldRenderFace(
                        level, pos, state, level.getBlockState(neighbor), direction)) {
                    visibleFaces |= 1 << index;
                }
                lights[index] = LevelRenderer.getLightCoords(level, neighbor);
            }
            int color = (Math.round(MAX_ALPHA * heat * 255.0F) << 24) | 0xFF1209;
            blocks.add(
                    new HeatBlock(
                            Vec3.atLowerCornerOf(pos).subtract(camera),
                            entry.quads,
                            visibleFaces,
                            lights,
                            color));
        }
        event.getRenderState().setRenderData(FRAME, blocks.isEmpty() ? null : List.copyOf(blocks));
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent.AfterOpaqueFeatures event) {
        List<HeatBlock> blocks = event.getLevelRenderState().getRenderData(FRAME);
        if (blocks == null) return;
        MultiBufferSource.BufferSource buffers =
                ((LevelRendererAccessor) event.getLevelRenderer())
                        .getRenderBuffers()
                        .bufferSource();
        PoseStack pose = event.getPoseStack();
        WorldOverlayRenderTypes.withView(
                event.getModelViewMatrix(),
                () -> {
                    VertexConsumer vertices = buffers.getBuffer(HEAT_LAYER);
                    QuadInstance instance = new QuadInstance();
                    for (HeatBlock block : blocks) {
                        pose.pushPose();
                        try {
                            pose.translate(block.cameraRelative);
                            instance.setColor(block.color);
                            for (int face = 0; face < block.quads.size(); face++) {
                                if (face < DIRECTIONS.length
                                        && (block.visibleFaces & (1 << face)) == 0) continue;
                                for (BakedQuad quad : block.quads.get(face)) {
                                    Direction normal = quad.direction();
                                    instance.setLightCoords(block.lights[normal.ordinal()]);
                                    pose.pushPose();
                                    try {
                                        pose.translate(
                                                normal.getStepX() * SURFACE_OFFSET,
                                                normal.getStepY() * SURFACE_OFFSET,
                                                normal.getStepZ() * SURFACE_OFFSET);
                                        vertices.putBakedQuad(pose.last(), quad, instance);
                                    } finally {
                                        pose.popPose();
                                    }
                                }
                            }
                        } finally {
                            pose.popPose();
                        }
                    }
                    buffers.endBatch(HEAT_LAYER);
                });
    }

    private record HeatBlock(
            Vec3 cameraRelative,
            List<List<BakedQuad>> quads,
            int visibleFaces,
            int[] lights,
            int color) {}

    private static final class Entry {
        float previous;
        float heat;
        float start;
        float target;
        int elapsed = 5;
        BlockState state;
        BlockStateModel model;
        ModelData raw;
        List<List<BakedQuad>> quads = List.of();

        void ensureModel(
                ClientLevel level,
                BlockPos pos,
                BlockState state,
                BlockStateModel model,
                ModelData raw) {
            if (this.state == state && this.model == model && this.raw == raw) return;
            List<BlockStateModelPart> parts = new ArrayList<>();
            model.collectParts(level, pos, state, RandomSource.create(state.getSeed(pos)), parts);
            List<List<BakedQuad>> generated = new ArrayList<>(DIRECTIONS.length + 1);
            for (int face = 0; face <= DIRECTIONS.length; face++) {
                Direction direction = face < DIRECTIONS.length ? DIRECTIONS[face] : null;
                List<BakedQuad> list = new ArrayList<>();
                for (BlockStateModelPart part : parts) {
                    for (BakedQuad quad : part.getQuads(direction)) {
                        if (quad.materialInfo().layer() != ChunkSectionLayer.TRANSLUCENT)
                            list.add(quad);
                    }
                }
                generated.add(List.copyOf(list));
            }
            this.state = state;
            this.model = model;
            this.raw = raw;
            this.quads = List.copyOf(generated);
        }
    }
}
