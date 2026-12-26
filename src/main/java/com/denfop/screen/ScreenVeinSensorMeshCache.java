package com.denfop.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ScreenVeinSensorMeshCache implements AutoCloseable {
    private static final int INITIAL_BUFFER_CAPACITY = 1 << 20;
    private static final int MAX_BLOCKS_PER_SEGMENT = 4096;
    private static final int ALL_FACES = (1 << Direction.values().length) - 1;

    private final LinkedHashMap<RenderType, BuildLayer> builders = new LinkedHashMap<>();
    private final List<PendingLayer> pendingUploads = new ArrayList<>();
    private final List<GpuLayer> gpuLayers = new ArrayList<>();
    private final List<GpuLayer> orderedGpuLayers = new ArrayList<>();

    private int pendingUploadIndex;
    private boolean cpuBuildFinished;
    private boolean uploadFinished;
    private boolean closed;

    private long submittedBlocks;
    private long submittedFluidQuads;
    private long unsupportedRenderTypes;
    private long uploadedVertices;
    private long uploadedIndices;
    private long cpuBuildNanos;
    private long gpuUploadNanos;
    private float lastSortYaw = Float.NaN;
    private float lastSortPitch = Float.NaN;

    public void beginBuild() {
        closeResources();
        this.closed = false;
        this.pendingUploadIndex = 0;
        this.cpuBuildFinished = false;
        this.uploadFinished = false;
        this.submittedBlocks = 0L;
        this.submittedFluidQuads = 0L;
        this.unsupportedRenderTypes = 0L;
        this.uploadedVertices = 0L;
        this.uploadedIndices = 0L;
        this.cpuBuildNanos = 0L;
        this.gpuUploadNanos = 0L;
        this.lastSortYaw = Float.NaN;
        this.lastSortPitch = Float.NaN;
    }

    public void addBlock(
            Minecraft minecraft,
            ClientLevel level,
            PoseStack pose,
            BlockState state,
            BlockPos worldPos,
            float sceneX,
            float sceneY,
            float sceneZ,
            int visibleFaceMask,
            int argbTint,
            RandomSource random,
            RenderType outputType
    ) {
        ensureBuilding();
        Objects.requireNonNull(minecraft, "minecraft");
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(pose, "pose");
        Objects.requireNonNull(worldPos, "worldPos");
        Objects.requireNonNull(random, "random");

        if (state == null || state.isAir() || state.getRenderShape() == RenderShape.INVISIBLE) {
            return;
        }

        final long startedAt = System.nanoTime();
        final int faceMask = visibleFaceMask & ALL_FACES;
        if (faceMask == 0) {
            this.submittedBlocks++;
            return;
        }

        final BlockRenderDispatcher dispatcher = minecraft.getBlockRenderer();
        final net.minecraft.client.resources.model.BakedModel model = dispatcher.getBlockModel(state);
        final ModelData modelData = ModelData.EMPTY;
        final long seed = worldPos.asLong() ^ ((long) state.hashCode() << 32);
        random.setSeed(seed);
        final Iterable<RenderType> renderTypes = model.getRenderTypes(state, random, modelData);
        if (renderTypes == null) {
            this.submittedBlocks++;
            return;
        }

        final float tintA = ((argbTint >>> 24) & 0xFF) / 255.0F;
        final float tintR = ((argbTint >>> 16) & 0xFF) / 255.0F;
        final float tintG = ((argbTint >>> 8) & 0xFF) / 255.0F;
        final float tintB = (argbTint & 0xFF) / 255.0F;
        final LinkedHashMap<RenderType, BuildLayer> touchedLayers = new LinkedHashMap<>();

        pose.pushPose();
        try {
            pose.translate(sceneX, sceneY, sceneZ);
            for (RenderType sourceType : renderTypes) {
                if (sourceType == null) {
                    continue;
                }

                RenderType destinationType = outputType == null ? sourceType : outputType;
                BuildLayer layer = getOrCreateLayer(destinationType);
                if (layer == null) {
                    this.unsupportedRenderTypes++;
                    continue;
                }

                layer.faceFilter.configure(layer.builder, faceMask, tintR, tintG, tintB, tintA);
                MultiBufferSource routedSource = ignored -> layer.faceFilter;
                random.setSeed(seed);
                dispatcher.renderSingleBlock(
                        state,
                        pose,
                        routedSource,
                        LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY,
                        modelData,
                        sourceType
                );
                touchedLayers.putIfAbsent(destinationType, layer);
            }

            for (Map.Entry<RenderType, BuildLayer> entry : touchedLayers.entrySet()) {
                BuildLayer layer = entry.getValue();
                if (++layer.blockCount >= MAX_BLOCKS_PER_SEGMENT) {
                    flushLayer(entry.getKey(), layer);
                }
            }
        } finally {
            pose.popPose();
            this.cpuBuildNanos += System.nanoTime() - startedAt;
            this.submittedBlocks++;
        }
    }

    public void addFluid(
            RenderType renderType,
            TextureAtlasSprite sprite,
            int argbTint,
            float sceneX,
            float sceneY,
            float sceneZ,
            float topOffset
    ) {
        ensureBuilding();
        if (renderType == null || sprite == null) {
            return;
        }
        if (renderType.format() != DefaultVertexFormat.BLOCK || renderType.mode() != com.mojang.blaze3d.vertex.VertexFormat
                .Mode.QUADS) {
            return;
        }

        final long startedAt = System.nanoTime();
        final BuildLayer buildLayer = getOrCreateLayer(renderType);
        if (buildLayer == null) {
            return;
        }
        final VertexConsumer vertex = buildLayer.builder;
        final int alpha = (argbTint >>> 24) & 0xFF;
        final int red = (argbTint >>> 16) & 0xFF;
        final int green = (argbTint >>> 8) & 0xFF;
        final int blue = argbTint & 0xFF;
        final float y = topOffset;
        final Matrix4f matrix = new Matrix4f().translation(sceneX, sceneY, sceneZ);

        vertex.addVertex(matrix, 0.0F, y, 0.0F)
                .setColor(red, green, blue, alpha)
                .setUv(sprite.getU0(), sprite.getV0())
                .setLight(LightTexture.FULL_BRIGHT)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(0.0F, 1.0F, 0.0F);
        vertex.addVertex(matrix, 0.0F, y, 1.0F)
                .setColor(red, green, blue, alpha)
                .setUv(sprite.getU0(), sprite.getV1())
                .setLight(LightTexture.FULL_BRIGHT)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(0.0F, 1.0F, 0.0F);
        vertex.addVertex(matrix, 1.0F, y, 1.0F)
                .setColor(red, green, blue, alpha)
                .setUv(sprite.getU1(), sprite.getV1())
                .setLight(LightTexture.FULL_BRIGHT)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(0.0F, 1.0F, 0.0F);
        vertex.addVertex(matrix, 1.0F, y, 0.0F)
                .setColor(red, green, blue, alpha)
                .setUv(sprite.getU1(), sprite.getV0())
                .setLight(LightTexture.FULL_BRIGHT)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(0.0F, 1.0F, 0.0F);

        this.submittedFluidQuads++;
        this.cpuBuildNanos += System.nanoTime() - startedAt;
        if (++buildLayer.blockCount >= MAX_BLOCKS_PER_SEGMENT) {
            flushLayer(renderType, buildLayer);
        }
    }

    public void finishCpuBuild() {
        ensureBuilding();
        for (Map.Entry<RenderType, BuildLayer> entry : List.copyOf(this.builders.entrySet())) {
            flushLayer(entry.getKey(), entry.getValue());
        }
        this.builders.clear();
        this.cpuBuildFinished = true;
        this.uploadFinished = this.pendingUploads.isEmpty() && this.pendingUploadIndex == 0;
    }

    public int uploadPending(int maxLayers, float yawDegrees, float pitchDegrees) {
        if (this.closed || this.uploadFinished || maxLayers <= 0
                || this.pendingUploadIndex >= this.pendingUploads.size()) {
            return 0;
        }

        resortSortedLayers(yawDegrees, pitchDegrees);

        final long startedAt = System.nanoTime();
        int uploaded = 0;
        while (uploaded < maxLayers && this.pendingUploadIndex < this.pendingUploads.size()) {
            PendingLayer pending = this.pendingUploads.get(this.pendingUploadIndex++);
            VertexBuffer vertexBuffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            boolean bound = false;
            MeshData.SortState sortState = null;
            ByteBufferBuilder.Result initialSortedIndices = null;
            boolean keepSortAllocator = false;
            boolean sortAllocatorTransferred = false;
            try {
                if (pending.renderType.sortOnUpload()) {
                    VertexSorting sorting = createSceneSorting(yawDegrees, pitchDegrees);
                    sortState = pending.meshData.sortQuads(pending.allocator, sorting);
                    keepSortAllocator = sortState != null;
                    if (sortState != null) {
                        initialSortedIndices = sortState.buildSortedIndexBuffer(pending.allocator, sorting);
                    }
                }
                vertexBuffer.bind();
                bound = true;
                vertexBuffer.upload(pending.meshData);
                if (initialSortedIndices != null) {
                    vertexBuffer.uploadIndexBuffer(initialSortedIndices);
                }
                MeshData.DrawState drawState = pending.meshData.drawState();
                this.uploadedVertices += drawState.vertexCount();
                this.uploadedIndices += drawState.indexCount();
                GpuLayer uploadedLayer = new GpuLayer(pending.renderType, vertexBuffer,
                        drawState.vertexCount(), drawState.indexCount(), sortState,
                        keepSortAllocator ? pending.allocator : null);
                this.gpuLayers.add(uploadedLayer);
                this.orderedGpuLayers.add(uploadedLayer);
                this.orderedGpuLayers.sort((a, b) -> Integer.compare(renderOrder(a.renderType), renderOrder(b.renderType)));
                sortAllocatorTransferred = keepSortAllocator;
                vertexBuffer = null;
            } finally {
                if (bound) {
                    VertexBuffer.unbind();
                }
                if (initialSortedIndices != null) {
                    initialSortedIndices.close();
                }
                pending.meshData.close();
                if (!sortAllocatorTransferred) {
                    pending.allocator.close();
                }
                if (vertexBuffer != null) {
                    vertexBuffer.close();
                }
                this.pendingUploads.set(this.pendingUploadIndex - 1, null);
            }
            uploaded++;
        }

        if (this.pendingUploadIndex >= this.pendingUploads.size()) {
            this.pendingUploads.clear();
            this.pendingUploadIndex = 0;
            this.uploadFinished = this.cpuBuildFinished;
        }
        this.gpuUploadNanos += System.nanoTime() - startedAt;
        return uploaded;
    }

    public void render(Matrix4f modelViewMatrix, Matrix4f projectionMatrix, float colorModulatorAlpha,
            float yawDegrees, float pitchDegrees) {
        if (this.gpuLayers.isEmpty()) {
            return;
        }
        resortSortedLayers(yawDegrees, pitchDegrees);
        for (GpuLayer layer : this.orderedGpuLayers) {
            if (layer.vertexBuffer.isInvalid()) {
                continue;
            }
            layer.renderType.setupRenderState();
            try {
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, colorModulatorAlpha);
                ShaderInstance shader = RenderSystem.getShader();
                if (shader == null) {
                    continue;
                }
                layer.vertexBuffer.bind();
                layer.vertexBuffer.drawWithShader(modelViewMatrix, projectionMatrix, shader);
            } finally {
                VertexBuffer.unbind();
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                layer.renderType.clearRenderState();
            }
        }
    }

    public boolean isCpuBuildFinished() {
        return this.cpuBuildFinished;
    }

    public boolean isUploadFinished() {
        return this.uploadFinished;
    }

    public boolean hasUploadedMeshes() {
        return !this.gpuLayers.isEmpty();
    }

    public boolean isReady() {
        return this.cpuBuildFinished && this.uploadFinished;
    }

    public int getDrawCallCount() {
        return this.gpuLayers.size();
    }

    public long getSubmittedBlocks() {
        return this.submittedBlocks;
    }

    public long getSubmittedFluidQuads() {
        return this.submittedFluidQuads;
    }

    public long getUnsupportedRenderTypes() {
        return this.unsupportedRenderTypes;
    }

    public long getUploadedVertices() {
        return this.uploadedVertices;
    }

    public long getUploadedIndices() {
        return this.uploadedIndices;
    }

    public long getCpuBuildNanos() {
        return this.cpuBuildNanos;
    }

    public long getGpuUploadNanos() {
        return this.gpuUploadNanos;
    }

    @Override
    public void close() {
        if (this.closed) {
            return;
        }
        closeResources();
        this.closed = true;
    }

    private BuildLayer getOrCreateLayer(RenderType renderType) {
        if (renderType == null || renderType.format() != DefaultVertexFormat.BLOCK
                || renderType.mode() != com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS) {
            return null;
        }
        return this.builders.computeIfAbsent(renderType, type -> {
            int capacity = Math.max(INITIAL_BUFFER_CAPACITY, Math.min(type.bufferSize(), 4 << 20));
            ByteBufferBuilder allocator = new ByteBufferBuilder(capacity);
            BufferBuilder builder = new BufferBuilder(allocator, type.mode(), type.format());
            return new BuildLayer(allocator, builder);
        });
    }

    private void flushLayer(RenderType renderType, BuildLayer layer) {
        if (this.builders.get(renderType) != layer) {
            return;
        }
        this.builders.remove(renderType);
        MeshData mesh = layer.builder.build();
        if (mesh == null) {
            layer.allocator.close();
            return;
        }
        this.pendingUploads.add(new PendingLayer(renderType, mesh, layer.allocator));
        this.uploadFinished = false;
    }

    private void ensureBuilding() {
        if (this.closed || this.cpuBuildFinished) {
            throw new IllegalStateException("Mesh cache is not in a writable build state. Call beginBuild() first.");
        }
    }

    private void closeResources() {
        for (GpuLayer layer : this.gpuLayers) {
            layer.vertexBuffer.close();
            if (layer.sortAllocator != null) {
                layer.sortAllocator.close();
            }
        }
        this.gpuLayers.clear();
        this.orderedGpuLayers.clear();

        for (BuildLayer layer : this.builders.values()) {
            layer.allocator.close();
        }
        this.builders.clear();

        for (PendingLayer pending : this.pendingUploads) {
            if (pending != null) {
                pending.meshData.close();
                pending.allocator.close();
            }
        }
        this.pendingUploads.clear();
        this.pendingUploadIndex = 0;
        this.cpuBuildFinished = false;
        this.uploadFinished = false;
    }

    private static final class BuildLayer {
        private final ByteBufferBuilder allocator;
        private final BufferBuilder builder;
        private final FaceMaskVertexConsumer faceFilter = new FaceMaskVertexConsumer();
        private int blockCount;

        private BuildLayer(ByteBufferBuilder allocator, BufferBuilder builder) {
            this.allocator = allocator;
            this.builder = builder;
        }
    }

    private static final class PendingLayer {
        private final RenderType renderType;
        private final MeshData meshData;
        private final ByteBufferBuilder allocator;

        private PendingLayer(RenderType renderType, MeshData meshData, ByteBufferBuilder allocator) {
            this.renderType = renderType;
            this.meshData = meshData;
            this.allocator = allocator;
        }
    }

    private static int renderOrder(RenderType renderType) {
        int chunkLayerId = renderType.getChunkLayerId();
        return chunkLayerId < 0 ? Integer.MAX_VALUE : chunkLayerId;
    }

    private VertexSorting createSceneSorting(float yawDegrees, float pitchDegrees) {
        Matrix4f rotation = new Matrix4f()
                .scale(1.0F, -1.0F, 1.0F)
                .rotate(com.mojang.math.Axis.XP.rotationDegrees(pitchDegrees))
                .rotate(com.mojang.math.Axis.YP.rotationDegrees(yawDegrees));
        final float m02 = rotation.m02();
        final float m12 = rotation.m12();
        final float m22 = rotation.m22();
        final float m32 = rotation.m32();
        return VertexSorting.byDistance(vector ->
                m02 * vector.x + m12 * vector.y + m22 * vector.z + m32);
    }

    private void resortSortedLayers(float yawDegrees, float pitchDegrees) {
        if (Float.compare(this.lastSortYaw, yawDegrees) == 0
                && Float.compare(this.lastSortPitch, pitchDegrees) == 0) {
            return;
        }
        VertexSorting sorting = createSceneSorting(yawDegrees, pitchDegrees);
        for (GpuLayer layer : this.gpuLayers) {
            if (layer.sortState == null || layer.sortAllocator == null || layer.vertexBuffer.isInvalid()) {
                continue;
            }
            ByteBufferBuilder.Result sortedIndices = layer.sortState.buildSortedIndexBuffer(layer.sortAllocator,
                    sorting);
            if (sortedIndices == null) {
                continue;
            }
            boolean bound = false;
            try {
                layer.vertexBuffer.bind();
                bound = true;
                layer.vertexBuffer.uploadIndexBuffer(sortedIndices);
            } finally {
                if (bound) {
                    VertexBuffer.unbind();
                }
                sortedIndices.close();
            }
        }
        this.lastSortYaw = yawDegrees;
        this.lastSortPitch = pitchDegrees;
    }

    private static final class GpuLayer {
        private final RenderType renderType;
        private final VertexBuffer vertexBuffer;
        private final MeshData.SortState sortState;
        private final ByteBufferBuilder sortAllocator;
        @SuppressWarnings("unused")
        private final int vertexCount;
        @SuppressWarnings("unused")
        private final int indexCount;

        private GpuLayer(RenderType renderType, VertexBuffer vertexBuffer, int vertexCount, int indexCount,
                MeshData.SortState sortState, ByteBufferBuilder sortAllocator) {
            this.renderType = renderType;
            this.vertexBuffer = vertexBuffer;
            this.vertexCount = vertexCount;
            this.indexCount = indexCount;
            this.sortState = sortState;
            this.sortAllocator = sortAllocator;
        }
    }

    private static final class FaceMaskVertexConsumer implements VertexConsumer {
        private VertexConsumer delegate;
        private int visibleFaceMask = ALL_FACES;
        private float tintR = 1.0F;
        private float tintG = 1.0F;
        private float tintB = 1.0F;
        private float tintA = 1.0F;
        private final int[] fullBrightLights = {
            LightTexture.FULL_BRIGHT, LightTexture.FULL_BRIGHT,
                    LightTexture.FULL_BRIGHT, LightTexture.FULL_BRIGHT
        };

        private void configure(VertexConsumer delegate, int visibleFaceMask,
                float tintR, float tintG, float tintB, float tintA) {
            this.delegate = delegate;
            this.visibleFaceMask = visibleFaceMask;
            this.tintR = tintR;
            this.tintG = tintG;
            this.tintB = tintB;
            this.tintA = tintA;
        }

        private boolean isVisible(net.minecraft.client.renderer.block.model.BakedQuad quad) {
            Direction direction = quad.getDirection();

            return (this.visibleFaceMask & 1 << direction.ordinal()) != 0;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            this.delegate.setColor(
                    Math.round(red * this.tintR),
                    Math.round(green * this.tintG),
                    Math.round(blue * this.tintB),
                    Math.round(alpha * this.tintA)
            );
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            this.delegate.setNormal(x, y, z);
            return this;
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, net.minecraft.client.renderer.block.model.BakedQuad quad,
                float red, float green, float blue, float alpha,
                int light, int overlay) {
            if (isVisible(quad)) {
                this.delegate.putBulkData(pose, quad,
                        red * this.tintR, green * this.tintG, blue * this.tintB, alpha * this.tintA,
                        LightTexture.FULL_BRIGHT, overlay);
            }
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, net.minecraft.client.renderer.block.model.BakedQuad quad,
                float[] brightnesses,
                float red, float green, float blue, float alpha,
                int[] lights, int overlay, boolean useQuadColor) {
            if (isVisible(quad)) {
                this.delegate.putBulkData(pose, quad, brightnesses,
                        red * this.tintR, green * this.tintG, blue * this.tintB, alpha * this.tintA,
                        this.fullBrightLights, overlay, useQuadColor);
            }
        }
    }
}
