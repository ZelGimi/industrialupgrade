package com.denfop.client.pollution;

import com.denfop.api.pollution.analyzer.PollutionAnalyzerWorldPreviewCache.PreviewChunk;
import com.denfop.api.pollution.analyzer.PollutionAnalyzerWorldPreviewCache.PreviewFluidCell;
import com.denfop.api.pollution.analyzer.PollutionAnalyzerWorldPreviewCache.PreviewSolid;
import com.denfop.screen.ScreenVeinSensorMeshCache;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


final class PollutionPreviewMeshes implements AutoCloseable {

    private static final int BLOCKS_PER_FRAME = 384;
    private final Map<Long, ChunkMesh> meshes = new LinkedHashMap<>();
    private final Map<Long, PreviewFluidCell> fluids = new HashMap<>();
    private final PoseStack buildPose = new PoseStack();
    private final BlockPos.MutableBlockPos worldPos = new BlockPos.MutableBlockPos();
    private final RandomSource random = RandomSource.create();
    private List<PreviewChunk> chunks = List.of();
    private ClientLevel level;
    private BlockStateModelSet modelSet;

    void prepare(Minecraft minecraft, ClientLevel level, List<PreviewChunk> chunks, float yaw, float pitch) {
        var modelSet = minecraft.getModelManager().getBlockStateModelSet();
        if (this.level != level || this.modelSet != modelSet) {
            close();
            this.level = level;
            this.modelSet = modelSet;
        }
        if (this.chunks != chunks) {
            updateSnapshot(chunks);
        }

        int remaining = BLOCKS_PER_FRAME;
        for (ChunkMesh chunk : this.meshes.values()) {
            if (remaining > 0 && !chunk.cache.isCpuBuildFinished()) {
                remaining -= buildChunk(minecraft, level, chunk, remaining);
            }
            if (!chunk.cache.isUploadFinished() && chunk.cache.uploadPending(1, yaw, pitch) > 0) {
                break;
            }
            if (remaining == 0) {
                break;
            }
        }
    }

    private void updateSnapshot(List<PreviewChunk> chunks) {
        var previous = new LinkedHashMap<>(this.meshes);
        this.meshes.clear();
        this.fluids.clear();
        for (PreviewChunk chunk : chunks) {
            long key = ChunkPos.pack(chunk.getChunkX(), chunk.getChunkZ());
            ChunkMesh old = previous.remove(key);
            if (old != null && old.blocks.equals(chunk.getSolids())) {
                this.meshes.put(key, old);
            } else {
                if (old != null) {
                    old.cache.close();
                }
                this.meshes.put(key, new ChunkMesh(chunk));
            }
            for (PreviewFluidCell fluid : chunk.getFluids()) {
                int worldX = (chunk.getChunkX() << 4) + fluid.getLocalX();
                int worldZ = (chunk.getChunkZ() << 4) + fluid.getLocalZ();
                this.fluids.put(BlockPos.asLong(worldX, fluid.getWorldY(), worldZ), fluid);
            }
        }
        previous.values().forEach(mesh -> mesh.cache.close());
        this.chunks = chunks;
    }

    private int buildChunk(Minecraft minecraft, ClientLevel level, ChunkMesh chunk, int budget) {
        int start = chunk.nextBlock;
        int end = Math.min(start + budget, chunk.blocks.size());
        while (chunk.nextBlock < end) {
            PreviewSolid block = chunk.blocks.get(chunk.nextBlock++);
            this.worldPos.set(chunk.originX + block.localX(), block.worldY(), chunk.originZ + block.localZ());
            chunk.cache.addBlock(minecraft, level, this.buildPose, block.state(), this.worldPos,
                    block.localX() - 8.0F, block.worldY(), block.localZ() - 8.0F, block.exposureMask(), -1,
                    this.random, null);
        }
        if (chunk.nextBlock == chunk.blocks.size()) {
            chunk.cache.finishCpuBuild();
        }
        return end - start;
    }

    void draw(long chunkKey, Matrix4f pose, int globalBaseY, float yaw, float pitch) {
        ChunkMesh chunk = this.meshes.get(chunkKey);
        if (chunk != null && chunk.cache.hasUploadedMeshes()) {

            chunk.cache.render(new Matrix4f(pose).translate(0, 1 - globalBaseY, 0), null, 1, yaw, pitch);
        }
    }

    Map<Long, PreviewFluidCell> fluids() {
        return this.fluids;
    }

    @Override
    public void close() {
        this.meshes.values().forEach(mesh -> mesh.cache.close());
        this.meshes.clear();
        this.fluids.clear();
        this.chunks = List.of();
        this.level = null;
        this.modelSet = null;
    }

    private static final class ChunkMesh {
        private final ScreenVeinSensorMeshCache cache = new ScreenVeinSensorMeshCache();
        private final int originX;
        private final int originZ;
        private final List<PreviewSolid> blocks;
        private int nextBlock;

        private ChunkMesh(PreviewChunk chunk) {
            this.originX = chunk.getChunkX() << 4;
            this.originZ = chunk.getChunkZ() << 4;
            this.blocks = List.copyOf(chunk.getSolids());
            this.cache.beginBuild();
        }
    }
}
