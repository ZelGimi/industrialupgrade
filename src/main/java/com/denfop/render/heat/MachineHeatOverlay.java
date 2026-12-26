package com.denfop.render.heat;

import com.denfop.blockentity.base.BlockEntityBase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.event.level.LevelEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Mod.EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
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
        if (!(tile.getLevel() instanceof ClientLevel level))
            return;
        if (currentLevel != level) {
            HOT.clear();
            currentLevel = level;
        }
        Entry entry = HOT.get(tile);
        if (entry == null && target <= 0.0F)
            return;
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
        entry.heat = entry.elapsed == 5 ? entry.target
                : Mth.lerp(entry.elapsed / 5.0F, entry.start, entry.target);
        if (target == 0.0F && entry.heat == 0.0F && entry.previous == 0.0F)
            HOT.remove(tile);
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() == currentLevel)
            clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        HOT.clear();
        currentLevel = null;
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)
            return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level != currentLevel || HOT.isEmpty() || !MachineHeatRenderType.isReady())
            return;

        float partial = Mth.clamp(event.getPartialTick(), 0.0F, 1.0F);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = null;
        Iterator<Map.Entry<BlockEntityBase, Entry>> iterator = HOT.entrySet().iterator();
        try {
            while (iterator.hasNext()) {
                Map.Entry<BlockEntityBase, Entry> item = iterator.next();
                BlockEntityBase tile = item.getKey();
                BlockPos pos = tile.getBlockPos();
                if (tile.isRemoved() || tile.getLevel() != level || !level.hasChunkAt(pos)
                        || level.getBlockEntity(pos) != tile) {
                    iterator.remove();
                    continue;
                }
                Entry entry = item.getValue();
                float heat = Mth.lerp(partial, entry.previous, entry.heat);
                float alpha = MAX_ALPHA * Mth.clamp(heat, 0.0F, 1.0F);
                if (alpha <= 0.0F || camera.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > RANGE_SQUARED)
                    continue;
                if (event.getFrustum() != null && !event.getFrustum().isVisible(new AABB(pos).inflate(0.01D)))
                    continue;

                BlockState state = tile.getBlockState();
                if (state.getRenderShape() != RenderShape.MODEL)
                    continue;
                BakedModel model = mc.getBlockRenderer().getBlockModel(state);
                if (model == null)
                    continue;
                ModelData raw = level.getModelDataManager() == null ? ModelData.EMPTY : level.getModelDataManager().getAt(pos);
                if (raw == null)
                    raw = ModelData.EMPTY;
                entry.ensureModel(level, pos, state, model, raw);

                if (consumer == null)
                    consumer = buffers.getBuffer(HEAT_LAYER);
                pose.pushPose();
                try {
                    pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);

                    for (int face = 0; face < entry.quads.size(); face++) {
                        Direction direction = face < DIRECTIONS.length ? DIRECTIONS[face] : null;
                        if (direction != null && !Block.shouldRenderFace(state, level, pos, direction, pos.relative(direction)))
                            continue;
                        for (BakedQuad quad : entry.quads.get(face)) {
                            Direction normal = quad.getDirection();
                            int light = LevelRenderer.getLightColor(level, pos.relative(normal));

                            pose.pushPose();
                            try {
                                pose.translate(normal.getStepX() * SURFACE_OFFSET,
                                        normal.getStepY() * SURFACE_OFFSET, normal.getStepZ() * SURFACE_OFFSET);
                                consumer.putBulkData(pose.last(), quad, 1.0F, 0.07F, 0.035F, alpha,
                                        light, OverlayTexture.NO_OVERLAY, false);
                            } finally {
                                pose.popPose();
                            }
                        }
                    }
                } finally {
                    pose.popPose();
                }
            }
        } finally {
            if (consumer != null)
                buffers.endBatch(HEAT_LAYER);
        }
    }

    private static final class Entry {
        float previous;
        float heat;
        float start;
        float target;
        int elapsed = 5;
        BlockState state;
        BakedModel model;
        ModelData raw;
        List<List<BakedQuad>> quads = List.of();

        void ensureModel(ClientLevel level, BlockPos pos, BlockState state, BakedModel model, ModelData raw) {
            if (this.state == state && this.model == model && this.raw == raw)
                return;
            ModelData resolved = model.getModelData(level, pos, state, raw);
            if (resolved == null)
                resolved = ModelData.EMPTY;
            RandomSource random = RandomSource.create(state.getSeed(pos));
            List<RenderType> layers = new ArrayList<>();
            for (RenderType layer : model.getRenderTypes(state, random, resolved)) {
                if (layer != RenderType.translucent())
                    layers.add(layer);
            }
            List<List<BakedQuad>> generated = new ArrayList<>(DIRECTIONS.length + 1);
            for (int face = 0; face <= DIRECTIONS.length; face++) {
                Direction direction = face < DIRECTIONS.length ? DIRECTIONS[face] : null;
                List<BakedQuad> list = new ArrayList<>();
                Set<BakedQuad> seen = Collections.newSetFromMap(new IdentityHashMap<>());
                for (RenderType layer : layers) {
                    random.setSeed(state.getSeed(pos));
                    for (BakedQuad quad : model.getQuads(state, direction, random, resolved, layer)) {
                        if (seen.add(quad))
                            list.add(quad);
                    }
                }
                generated.add(list);
            }
            this.state = state;
            this.model = model;
            this.raw = raw;
            this.quads = generated;
        }
    }
}
